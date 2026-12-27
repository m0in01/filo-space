// Folio Local. The desktop UI and administration API never listen on the LAN.
package main

import (
	"crypto/ecdsa"
	"crypto/elliptic"
	"crypto/rand"
	"crypto/sha256"
	"crypto/subtle"
	"crypto/tls"
	"crypto/x509"
	"crypto/x509/pkix"
	"embed"
	"encoding/base64"
	"encoding/json"
	"errors"
	"flag"
	"fmt"
	"io/fs"
	"log"
	"math/big"
	"mime"
	"net"
	"net/http"
	"os"
	"os/exec"
	"path/filepath"
	"runtime"
	"sort"
	"strings"
	"sync"
	"time"
)

const desktop = "127.0.0.1:37841"
const origin = "http://" + desktop
const port = "37842"
const lan = "0.0.0.0:" + port

//go:embed public/*
var ui embed.FS

func text(b []byte) string   { return base64.RawURLEncoding.EncodeToString(b) }
func random() string         { var b [32]byte; rand.Read(b[:]); return text(b[:]) }
func digest(b []byte) string { d := sha256.Sum256(b); return text(d[:]) }
func match(value, hash string) bool {
	return len(value) == 43 && subtle.ConstantTimeCompare([]byte(digest([]byte(value))), []byte(hash)) == 1
}

type library struct {
	Private    json.RawMessage
	PrivateRev int64
	ID         string
	PrivateKey []byte
	PhoneHash  string
	Rev        int64
	Rows       json.RawMessage
}
type host struct {
	path         string
	pin          string
	mu           sync.Mutex
	lib          library
	lastPhone    time.Time
	confirmedRev int64
	inviteHash   string
	expiry       time.Time
	changed      chan struct{}
}

func load(path string) (*host, error) {
	h := &host{path: path, changed: make(chan struct{})}
	data, err := os.ReadFile(path)
	if errors.Is(err, fs.ErrNotExist) {
		key, err := ecdsa.GenerateKey(elliptic.P256(), rand.Reader)
		if err != nil {
			return nil, err
		}
		der, err := x509.MarshalECPrivateKey(key)
		if err != nil {
			return nil, err
		}
		if err = h.save(library{ID: random(), PrivateKey: der, Rows: json.RawMessage("{}")}); err != nil {
			return nil, err
		}
	} else if err != nil {
		return nil, err
	} else if json.Unmarshal(data, &h.lib) != nil || h.lib.ID == "" || len(h.lib.Rows) == 0 || h.lib.Rows[0] != '{' {
		return nil, errors.New("invalid library file, original preserved")
	}
	key, err := x509.ParseECPrivateKey(h.lib.PrivateKey)
	if err != nil {
		return nil, err
	}
	pub, err := x509.MarshalPKIXPublicKey(&key.PublicKey)
	if err != nil {
		return nil, err
	}
	h.pin = digest(pub)
	return h, nil
}

// Call under mu. The previous snapshot remains live until the write succeeds.
func (h *host) save(next library) error {
	f, err := os.CreateTemp(filepath.Dir(h.path), ".folio-*")
	if err != nil {
		return err
	}
	defer os.Remove(f.Name())
	enc := json.NewEncoder(f)
	enc.SetEscapeHTML(false)
	err = enc.Encode(next)
	if err == nil {
		err = f.Sync()
	}
	if e := f.Close(); err == nil {
		err = e
	}
	if err == nil {
		err = os.Rename(f.Name(), h.path)
	}
	if err != nil {
		return err
	}
	h.lib = next
	close(h.changed)
	h.changed = make(chan struct{})
	return nil
}

// The phone pins the persistent public key from the QR. Issue an IP SAN for
// the network address actually used, including after a DHCP/hotspot change.
func (h *host) tlsConfig() (*tls.Config, error) {
	key, err := x509.ParseECPrivateKey(h.lib.PrivateKey)
	if err != nil {
		return nil, err
	}
	var mu sync.Mutex
	certs := map[string]*tls.Certificate{}
	return &tls.Config{MinVersion: tls.VersionTLS12, GetCertificate: func(hello *tls.ClientHelloInfo) (*tls.Certificate, error) {
		if !isLocal(hello.Conn.RemoteAddr().String()) {
			return nil, errors.New("private network only")
		}
		ip := hello.Conn.LocalAddr().(*net.TCPAddr).IP
		mu.Lock()
		defer mu.Unlock()
		if c := certs[ip.String()]; c != nil && time.Until(c.Leaf.NotAfter) > 24*time.Hour {
			return c, nil
		}
		serial, err := rand.Int(rand.Reader, new(big.Int).Lsh(big.NewInt(1), 128))
		if err != nil {
			return nil, err
		}
		t := &x509.Certificate{Subject: pkix.Name{CommonName: "Folio Local"}, SerialNumber: serial, NotBefore: time.Now().Add(-24 * time.Hour), NotAfter: time.Now().AddDate(1, 0, 0), IPAddresses: []net.IP{ip}, KeyUsage: x509.KeyUsageDigitalSignature, ExtKeyUsage: []x509.ExtKeyUsage{x509.ExtKeyUsageServerAuth}}
		der, err := x509.CreateCertificate(rand.Reader, t, t, &key.PublicKey, key)
		if err != nil {
			return nil, err
		}
		c := &tls.Certificate{Certificate: [][]byte{der}, PrivateKey: key, Leaf: t}
		certs[ip.String()] = c
		return c, nil
	}}, nil
}
func isLocal(addr string) bool {
	host, _, _ := net.SplitHostPort(addr)
	ip := net.ParseIP(host)
	return ip.To4() != nil && (ip.IsPrivate() || ip.IsLoopback())
}

type adapter struct {
	Name string `json:"name"`
	IP   string `json:"ip"`
	rank int
}

func addresses() []adapter {
	out := []adapter{}
	interfaces, _ := net.Interfaces()
	for _, iface := range interfaces {
		if iface.Flags&net.FlagUp == 0 {
			continue
		}
		addrs, _ := iface.Addrs()
		for _, addr := range addrs {
			ip, _, err := net.ParseCIDR(addr.String())
			if err != nil || ip.To4() == nil || !ip.IsPrivate() {
				continue
			}
			name := strings.ToLower(iface.Name)
			rank := 1
			if strings.Contains(name, "wi-fi") || strings.Contains(name, "wifi") || strings.Contains(name, "wlan") {
				rank = 0
			}
			for _, bad := range []string{"wsl", "vethernet", "virtual", "docker", "vmware", "vpn"} {
				if strings.Contains(name, bad) {
					rank = 2
				}
			}
			// Windows mobile hotspot normally lives on the virtual Wi-Fi adapter.
			if ip.String() == "192.168.137.1" && (strings.Contains(name, "local area connection*") || strings.Contains(name, "wi-fi")) {
				rank = -1
			}
			out = append(out, adapter{iface.Name, ip.String(), rank})
		}
	}
	sort.SliceStable(out, func(i, j int) bool { return out[i].rank < out[j].rank })
	return out
}

func discovery(pin string) {
	sock, err := net.ListenPacket("udp4", lan)
	if err != nil {
		log.Println("Automatic IP discovery unavailable. Pair again after changing networks.")
		return
	}
	defer sock.Close()
	var buf [96]byte
	for {
		n, addr, err := sock.ReadFrom(buf[:])
		if err != nil {
			return
		}
		if isLocal(addr.String()) && string(buf[:n]) == "FOLIO_DISCOVER_V1" {
			sock.WriteTo([]byte("FOLIO_V1 "+pin), addr)
		}
	}
}

func (h *host) handler(local bool) http.Handler {
	sub, _ := fs.Sub(ui, "public")
	files := http.FileServer(http.FS(sub))
	return http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		w.Header().Set("X-Content-Type-Options", "nosniff")
		w.Header().Set("Cache-Control", "no-store")
		w.Header().Set("Referrer-Policy", "no-referrer")
		w.Header().Set("Cross-Origin-Resource-Policy", "same-origin")
		if !isLocal(r.RemoteAddr) {
			w.WriteHeader(403)
			return
		}
		if local {
			site := r.Header.Get("Sec-Fetch-Site")
			from := r.Header.Get("Origin")
			if r.Host != desktop || (from != "" && from != origin) || (site != "" && site != "none" && site != "same-origin") {
				w.WriteHeader(403)
				return
			}
			if !strings.HasPrefix(r.URL.Path, "/v1/") {
				policy := "default-src 'self'; base-uri 'none'; object-src 'none'; form-action 'self'; img-src 'self' data: blob:; style-src 'self' 'unsafe-inline'; script-src 'self'; frame-ancestors 'none'"
				if r.URL.Path == "/studio.html" {
					policy = "frame-ancestors 'self'"
				}
				w.Header().Set("Content-Security-Policy", policy)
				files.ServeHTTP(w, r)
				return
			}
			// Non-simple request, exact Host and Origin, no CORS or preflight.
			if r.Header.Get("X-Folio-Key") != "desktop" {
				w.WriteHeader(403)
				return
			}
		} else if r.Header.Get("Origin") != "" || r.TLS == nil {
			w.WriteHeader(403)
			return
		}
		h.api(w, r, local)
	})
}

func browser() { openURL(origin + "/") }
func openURL(url string) {
	var cmd *exec.Cmd
	switch runtime.GOOS {
	case "windows":
		cmd = exec.Command("rundll32.exe", "url.dll,FileProtocolHandler", url)
	case "darwin":
		cmd = exec.Command("open", url)
	default:
		cmd = exec.Command("xdg-open", url)
	}
	if err := cmd.Start(); err == nil {
		go cmd.Wait()
	}
}
func start() error {
	mime.AddExtensionType(".js", "text/javascript; charset=utf-8")
	mime.AddExtensionType(".css", "text/css; charset=utf-8")
	dir := flag.String("data", "", "library directory")
	headless := flag.Bool("no-browser", false, "do not open a browser")
	flag.Parse()
	if *dir == "" {
		base, err := os.UserConfigDir()
		if err != nil {
			return err
		}
		*dir = filepath.Join(base, "Folio Local")
	}
	l, err := net.Listen("tcp4", desktop)
	if err != nil {
		client := &http.Client{Timeout: 2 * time.Second, Transport: &http.Transport{}, CheckRedirect: func(*http.Request, []*http.Request) error { return http.ErrUseLastResponse }}
		req, _ := http.NewRequest("GET", origin+"/v1/status", nil)
		req.Header.Set("X-Folio-Key", "desktop")
		if resp, e := client.Do(req); e == nil {
			defer resp.Body.Close()
			if resp.Header.Get("X-Folio-Host") == "local-v1" && !*headless {
				browser()
				return nil
			}
		}
		return err
	}
	defer l.Close()
	phone, err := net.Listen("tcp4", lan)
	if err != nil {
		return err
	}
	defer phone.Close()
	if err = os.MkdirAll(*dir, 0700); err != nil {
		return err
	}
	h, err := load(filepath.Join(*dir, "library.json"))
	if err != nil {
		return err
	}
	cfg, err := h.tlsConfig()
	if err != nil {
		return err
	}
	go discovery(h.pin)
	done := make(chan error, 2)
	serve := func(listener net.Listener, local bool) {
		srv := http.Server{Handler: h.handler(local), ReadHeaderTimeout: 6 * time.Second, ReadTimeout: 22 * time.Second, WriteTimeout: 45 * time.Second, IdleTimeout: 50 * time.Second, MaxHeaderBytes: 32768, ErrorLog: log.New(os.Stderr, "Folio ", 0)}
		done <- srv.Serve(listener)
	}
	go serve(tls.NewListener(phone, cfg), false)
	go serve(l, true)
	fmt.Printf("\n  Folio Local    %s/\n\n  Keep this window running for automatic phone sync. You can minimize it.\n  Allow Folio on private networks if Windows asks.\n  Close this window or press Ctrl+C to stop.\n\n  Library folder  %s\n\n", origin, *dir)
	go tray(h)
	if !*headless {
		browser()
	}
	return <-done
}
func main() {
	if err := start(); err != nil {
		fmt.Fprintln(os.Stderr, "Could not start Folio.", err)
		if runtime.GOOS == "windows" {
			fmt.Println("Press Enter to close.")
			showError(err.Error())
		}
		os.Exit(1)
	}
}
