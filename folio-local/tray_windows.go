package main

import (
	"golang.org/x/sys/windows/registry"
	"os"
	"runtime"
	"syscall"
	"unsafe"
)

const hasTray = true
const runKey = `Software\Microsoft\Windows\CurrentVersion\Run`
const runName = "FolioLocal"

func enabled() bool {
	k, err := registry.OpenKey(registry.CURRENT_USER, runKey, registry.QUERY_VALUE)
	if err != nil {
		return false
	}
	defer k.Close()
	v, _, _ := k.GetStringValue(runName)
	return v != ""
}
func startup(on bool) error {
	k, _, err := registry.CreateKey(registry.CURRENT_USER, runKey, registry.SET_VALUE)
	if err != nil {
		return err
	}
	defer k.Close()
	if !on {
		if !enabled() {
			return nil
		}
		return k.DeleteValue(runName)
	}
	exe, err := os.Executable()
	if err != nil {
		return err
	}
	return k.SetStringValue(runName, `"`+exe+`" -no-browser`)
}

var user = syscall.NewLazyDLL("user32.dll")
var notify = syscall.NewLazyDLL("shell32.dll").NewProc("Shell_NotifyIconW")

func ptr(v *uint16) uintptr { return uintptr(unsafe.Pointer(v)) }
func str(s string) *uint16  { v, _ := syscall.UTF16PtrFromString(s); return v }
func showError(s string) {
	user.NewProc("MessageBoxW").Call(0, ptr(str(s)), ptr(str("Folio Local")), 16)
}

type point struct{ X, Y int32 }
type msg struct {
	Window  uintptr
	ID      uint32
	W, L    uintptr
	Time    uint32
	P       point
	Private uint32
}
type windowClass struct {
	Size, Style                   uint32
	Proc                          uintptr
	Extra, More                   int32
	Instance, Icon, Cursor, Brush uintptr
	Menu, Name                    *uint16
	Small                         uintptr
}
type note struct {
	Size                uint32
	Window              uintptr
	ID, Flags, Callback uint32
	Icon                uintptr
	Tip                 [128]uint16
	State, Mask         uint32
	Info                [256]uint16
	Version             uint32
	Title               [64]uint16
	InfoFlags           uint32
	Guid                [16]byte
	Balloon             uintptr
}

func tray(h *host) {
	runtime.LockOSThread()
	defer runtime.UnlockOSThread()
	instance, _, _ := syscall.NewLazyDLL("kernel32.dll").NewProc("GetModuleHandleW").Call(0)
	exe, _ := os.Executable()
	var small uintptr
	syscall.NewLazyDLL("shell32.dll").NewProc("ExtractIconExW").Call(ptr(str(exe)), 0, 0, uintptr(unsafe.Pointer(&small)), 1)
	if small == 0 {
		small, _, _ = user.NewProc("LoadIconW").Call(0, 32512)
	}
	restart, _, _ := user.NewProc("RegisterWindowMessageW").Call(ptr(str("TaskbarCreated")))
	n := note{ID: 1, Flags: 7, Callback: 0x8010, Icon: small}
	n.Size = uint32(unsafe.Sizeof(n))
	copy(n.Tip[:], syscall.StringToUTF16("Folio Local"))
	menu, _, _ := user.NewProc("CreatePopupMenu").Call()
	for i, label := range []string{"Open Folio", "Settings", "Quit Folio"} {
		user.NewProc("AppendMenuW").Call(menu, 0, uintptr(i+1), ptr(str(label)))
	}
	callback := syscall.NewCallback(func(hwnd uintptr, m uint32, w, l uintptr) uintptr {
		if widget != 0 && hwnd == widget {
			return widgetMessage(m, w, l)
		}
		switch m {
		case 0x312:
			if w == slot && registered {
				activate()
			}
			return 0
		case refreshMessage:
			widgetUpdate()
			return 0
		case changeMessage:
			var req desktopRequest
			select {
			case req = <-changes:
			default:
				return 0
			}
			msg := warning
			if req.next != nil {
				msg = install(*req.next, true)
				if msg == "" {
					warning = ""
					showWidget(h)
					msg = warning
				}
			}
			req.reply <- result{options, msg}
			return 0
		}
		if uintptr(m) == restart && restart != 0 {
			notify.Call(0, uintptr(unsafe.Pointer(&n)))
			return 0
		}
		if m == n.Callback {
			if l == 0x202 {
				activate()
			}
			if l == 0x205 {
				var p point
				user.NewProc("GetCursorPos").Call(uintptr(unsafe.Pointer(&p)))
				user.NewProc("SetForegroundWindow").Call(hwnd)
				sel, _, _ := user.NewProc("TrackPopupMenu").Call(menu, 0x102, uintptr(p.X), uintptr(p.Y), 0, hwnd, 0)
				switch sel {
				case 1:
					activate()
				case 2:
					go openURL(origin + "/#settings")
				case 3:
					notify.Call(2, uintptr(unsafe.Pointer(&n)))
					os.Exit(0)
				}
			}
			return 0
		}
		result, _, _ := user.NewProc("DefWindowProcW").Call(hwnd, uintptr(m), w, l)
		return result
	})
	cl := windowClass{Instance: instance, Name: str("FolioLocalTray"), Proc: callback, Icon: small}
	cl.Size = uint32(unsafe.Sizeof(cl))
	user.NewProc("RegisterClassExW").Call(uintptr(unsafe.Pointer(&cl)))
	n.Window, _, _ = user.NewProc("CreateWindowExW").Call(0, ptr(cl.Name), 0, 0, 0, 0, 0, 0, 0, 0, instance, 0)
	if n.Window == 0 {
		showError("Folio could not start its tray menu.")
		return
	}
	notify.Call(0, uintptr(unsafe.Pointer(&n)))
	trayHandle = n.Window
	loadOptions()
	showWidget(h)
	go watchLibrary(h)
	close(windowReady)
	var m msg
	for {
		ok, _, _ := user.NewProc("GetMessageW").Call(uintptr(unsafe.Pointer(&m)), 0, 0, 0)
		if int32(ok) <= 0 {
			break
		}
		user.NewProc("TranslateMessage").Call(uintptr(unsafe.Pointer(&m)))
		user.NewProc("DispatchMessageW").Call(uintptr(unsafe.Pointer(&m)))
	}
}
