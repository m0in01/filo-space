package main

import (
	"bytes"
	"context"
	"crypto/tls"
	"encoding/json"
	"io"
	"net/http"
	"net/http/httptest"
	"path/filepath"
	"strings"
	"testing"
	"time"
)

func fresh(t *testing.T) *host {
	t.Helper()
	h, err := load(filepath.Join(t.TempDir(), "library.json"))
	if err != nil {
		t.Fatal(err)
	}
	return h
}
func request(local bool, method, route, token, body, ver string) *http.Request {
	r := httptest.NewRequest(method, "https://"+desktop+"/v1/"+route, strings.NewReader(body))
	r.RemoteAddr = "192.168.1.2:55431"
	if local {
		r.Header.Set("X-Folio-Key", "desktop")
		r.Header.Set("Origin", origin)
		r.Header.Set("Sec-Fetch-Site", "same-origin")
	} else {
		r.Header.Set("Authorization", "Bearer "+token)
	}
	if ver != "" {
		r.Header.Set("X-Revision", ver)
	}
	return r
}
func run(handler http.Handler, r *http.Request) *httptest.ResponseRecorder {
	w := httptest.NewRecorder()
	handler.ServeHTTP(w, r)
	return w
}
func check(t *testing.T, w *httptest.ResponseRecorder, code int) object {
	t.Helper()
	if w.Code != code {
		t.Fatalf("expected %d, got %d", code, w.Code)
	}
	var result object
	if code == 200 {
		if err := json.Unmarshal(w.Body.Bytes(), &result); err != nil {
			t.Fatal(err)
		}
	}
	return result
}
func invite(t *testing.T, h *host) string {
	t.Helper()
	w := run(h.handler(true), request(true, "POST", "invite", "", "", ""))
	return check(t, w, 200)["invite"].(string)
}
func pair(t *testing.T, h *host) string {
	t.Helper()
	code := invite(t, h)
	send := func() *httptest.ResponseRecorder {
		return run(h.handler(false), request(false, "POST", "pair", code, "", ""))
	}
	result := check(t, send(), 200)
	check(t, send(), 401)
	return result["token"].(string)
}

func TestIsolation(t *testing.T) {
	h := fresh(t)
	gui, mobile := h.handler(true), h.handler(false)
	for _, alter := range []func(*http.Request){
		func(r *http.Request) { r.Host = "rebinding.invalid:37841" },
		func(r *http.Request) { r.Header.Set("Origin", "https://elsewhere.invalid") },
		func(r *http.Request) { r.Header.Set("Sec-Fetch-Site", "cross-site") },
		func(r *http.Request) { r.Header.Del("X-Folio-Key") },
	} {
		r := request(true, "POST", "invite", "", "", "")
		alter(r)
		check(t, run(gui, r), 403)
	}
	token := pair(t, h)
	for _, path := range []string{"revoke", "invite", "create"} {
		check(t, run(mobile, request(false, "POST", path, token, "", "")), 404)
	}
	check(t, run(mobile, request(false, "GET", "library", "", "", "")), 401)
	r := request(false, "GET", "library", token, "", "")
	r.RemoteAddr = "203.0.113.5:2000"
	check(t, run(mobile, r), 403)
	r.RemoteAddr = "192.168.2.3:222"
	r.TLS = nil
	check(t, run(mobile, r), 403)
}
func TestExpiryReplacementRevocation(t *testing.T) {
	h := fresh(t)
	mobile := h.handler(false)
	code := invite(t, h)
	h.expiry = time.Now().Add(-time.Second)
	check(t, run(mobile, request(false, "POST", "pair", code, "", "")), 401)
	prev := pair(t, h)
	token := pair(t, h)
	check(t, run(mobile, request(false, "GET", "library", prev, "", "")), 401)
	check(t, run(mobile, request(false, "GET", "library", token, "", "")), 200)
	check(t, run(h.handler(true), request(true, "POST", "revoke", "", "", "")), 200)
	check(t, run(mobile, request(false, "GET", "library", token, "", "")), 401)
}

const sample = `{"rev":0,"rows":{"entries/2":{"id":2,"type":"note","title":"Mobile","body":"A & B","bundleId":null,"archived":0,"pinned":0,"createdAt":1,"updatedAt":2,"textSizeSp":17}}}`

func TestLiveRestartAndConflict(t *testing.T) {
	h := fresh(t)
	token := pair(t, h)
	gui, mobile := h.handler(true), h.handler(false)
	wake := make(chan *httptest.ResponseRecorder, 1)
	go func() { wake <- run(mobile, request(false, "GET", "wait", token, "", "0")) }()
	time.Sleep(15 * time.Millisecond)
	check(t, run(gui, request(true, "PUT", "library", "", sample, "")), 200)
	select {
	case event := <-wake:
		check(t, event, 200)
	case <-time.After(time.Second):
		t.Fatal("change not delivered")
	}
	check(t, run(mobile, request(false, "PUT", "library", token, sample, "")), 409)
	check(t, run(mobile, request(false, "GET", "library", token, "", "1")), 304)
	h2, err := load(h.path)
	if err != nil {
		t.Fatal(err)
	}
	if h2.pin != h.pin || h2.lib.PhoneHash == token || h2.lib.ID != h.lib.ID {
		t.Fatal("identity changed")
	}
	out := run(h2.handler(false), request(false, "GET", "library", token, "", ""))
	check(t, out, 200)
	if !bytes.Contains(out.Body.Bytes(), []byte("A & B")) || bytes.Contains(out.Body.Bytes(), []byte("PrivateKey")) {
		t.Fatal("incorrect snapshot")
	}
}

func TestFailedSavePreservesState(t *testing.T) {
	h := fresh(t)
	h.path = filepath.Join(t.TempDir(), "absent", "file.json")
	check(t, run(h.handler(true), request(true, "PUT", "library", "", sample, "")), 507)
	if h.lib.Rev != 0 || string(h.lib.Rows) != "{}" {
		t.Fatal("unacknowledged save became visible")
	}
}
func TestBadInputs(t *testing.T) {
	h := fresh(t)
	for _, s := range []string{`{"rows":{}}`, `{"rev":0,"rows":null}`, `{"rev":0,"rows":{"__proto__":{}}}`, strings.Replace(sample, "entries/2", "entries/4", 1), strings.Replace(sample, "null", "3", 1)} {
		check(t, run(h.handler(true), request(true, "PUT", "library", "", s, "")), 400)
	}
}

func TestTLSAndLAN(t *testing.T) {
	h := fresh(t)
	server := httptest.NewUnstartedServer(h.handler(false))
	var err error
	server.TLS, err = h.tlsConfig()
	if err != nil {
		t.Fatal(err)
	}
	// Use a regular TLS listener because the certificate is selected per address.
	l := tls.NewListener(server.Listener, server.TLS)
	srv := &http.Server{Handler: h.handler(false)}
	go srv.Serve(l)
	defer srv.Close()
	conn, err := tls.Dial("tcp4", l.Addr().String(), &tls.Config{InsecureSkipVerify: true, VerifyConnection: func(cs tls.ConnectionState) error {
		cert := cs.PeerCertificates[0]
		if digest(cert.RawSubjectPublicKeyInfo) != h.pin {
			return io.ErrUnexpectedEOF
		}
		return cert.VerifyHostname("127.0.0.1")
	}})
	if err != nil {
		t.Fatal(err)
	}
	conn.Close()
}

func TestPrivateIsolation(t *testing.T) {
	h := fresh(t)
	token := pair(t, h)
	gui, mobile := h.handler(true), h.handler(false)
	payload := `{"rev":0,"box":{"salt":"abcdefghijklmnopqrstuv==","proof":"encrypted-proof","items":{"one":"sealed-canvas"}}}`
	check(t, run(mobile, request(false, "PUT", "private", "", payload, "")), 401)
	check(t, run(gui, request(true, "PUT", "private", "", payload, "")), 200)
	check(t, run(mobile, request(false, "PUT", "private", token, payload, "")), 409)
	check(t, run(mobile, request(false, "GET", "private", token, "", "1")), 304)
	check(t, run(gui, request(true, "PUT", "library", "", sample, "")), 200)
	h2, err := load(h.path)
	if err != nil {
		t.Fatal(err)
	}
	result := run(h2.handler(false), request(false, "GET", "private", token, "", ""))
	check(t, result, 200)
	if !strings.Contains(result.Body.String(), "sealed-canvas") {
		t.Fatal("lost private data")
	}
	normal := run(h2.handler(true), request(true, "GET", "library", "", "", ""))
	if strings.Contains(normal.Body.String(), "sealed-canvas") {
		t.Fatal("private record in public library")
	}
	check(t, run(mobile, request(false, "POST", "startup", token, "", "")), 404)
}

func TestPhonePresenceRequiresAcknowledgement(t *testing.T) {
	h := fresh(t)
	token := pair(t, h)
	gui, mobile := h.handler(true), h.handler(false)
	status := func(online, confirmed bool) {
		s := check(t, run(gui, request(true, "GET", "status", "", "", "")), 200)
		if s["online"] != online || s["caughtUp"] != confirmed {
			t.Fatalf("unexpected presence %v", s)
		}
	}
	status(false, false)
	check(t, run(mobile, request(false, "GET", "library", token, "", "")), 200)
	status(true, false)
	check(t, run(gui, request(true, "PUT", "library", "", sample, "")), 200)
	check(t, run(mobile, request(false, "GET", "wait", token, "", "0")), 200)
	status(true, false)
	r := request(false, "GET", "wait", token, "", "1")
	ctx, cancel := context.WithCancel(r.Context())
	cancel()
	check(t, run(mobile, r.WithContext(ctx)), 304)
	status(true, true)
	h.lastPhone = time.Now().Add(-time.Minute)
	status(false, false)
}
