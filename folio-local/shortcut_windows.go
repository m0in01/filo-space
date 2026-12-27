package main

import (
	"encoding/json"
	"golang.org/x/sys/windows/registry"
	"strings"
	"syscall"
	"time"
	"unsafe"
)

const optionsKey = `Software\Folio Local`
const changeMessage = 0x8038
const refreshMessage = 0x8039

var windowReady = make(chan struct{})
var trayHandle uintptr
var options = desktopOptions{Opacity: 90}
var warning string
var slot uintptr = 18
var registered bool

type result struct {
	value  desktopOptions
	status string
}
type desktopRequest struct {
	next  *desktopOptions
	reply chan result
}

var changes = make(chan desktopRequest, 1)

func configure(next *desktopOptions) (desktopOptions, string) {
	failure := "Folio’s tray is unavailable. Restart Folio."
	select {
	case <-windowReady:
	case <-time.After(2 * time.Second):
		return desktopOptions{}, failure
	}
	r := desktopRequest{next, make(chan result, 1)}
	select {
	case changes <- r:
	case <-time.After(time.Second):
		return desktopOptions{}, failure
	}
	user.NewProc("PostMessageW").Call(trayHandle, changeMessage, 0, 0)
	select {
	case reply := <-r.reply:
		return reply.value, reply.status
	case <-time.After(4 * time.Second):
		return desktopOptions{}, failure
	}
}
func install(d desktopOptions, persist bool) string {
	change := options.Key != d.Key || options.Mods != d.Mods || (!registered && d.Key != 0)
	alt := slot ^ 1
	if change && d.Key != 0 {
		ok, _, _ := user.NewProc("RegisterHotKey").Call(trayHandle, alt, uintptr(d.Mods)|0x4000, uintptr(d.Key))
		if ok == 0 {
			return "Windows reserved this combination or another app is using it."
		}
	}
	if persist {
		k, _, err := registry.CreateKey(registry.CURRENT_USER, optionsKey, registry.SET_VALUE)
		if err == nil {
			buf, _ := json.Marshal(d)
			err = k.SetStringValue("Desktop", string(buf))
			k.Close()
		}
		if err != nil {
			if change && d.Key != 0 {
				user.NewProc("UnregisterHotKey").Call(trayHandle, alt)
			}
			return "Could not save Windows preferences."
		}
	}
	if change {
		if registered {
			user.NewProc("UnregisterHotKey").Call(trayHandle, slot)
		}
		slot = alt
		registered = d.Key != 0
	}
	options = d
	return ""
}
func loadOptions() {
	k, e := registry.OpenKey(registry.CURRENT_USER, optionsKey, registry.QUERY_VALUE)
	if e != nil {
		return
	}
	defer k.Close()
	text, _, e := k.GetStringValue("Desktop")
	var d desktopOptions
	if e == nil && json.Unmarshal([]byte(text), &d) == nil && d.valid() {
		options = d
		warning = install(d, false)
	}
}

// Called only on the window thread. Never match by a note's title.
var folioWindow uintptr
var findFolio = syscall.NewCallback(func(handle, unused uintptr) uintptr {
	ok, _, _ := user.NewProc("IsWindowVisible").Call(handle)
	if ok == 0 {
		return 1
	}
	var title [384]uint16
	user.NewProc("GetWindowTextW").Call(handle, uintptr(unsafe.Pointer(&title[0])), uintptr(len(title)))
	if strings.HasPrefix(syscall.UTF16ToString(title[:]), "Folio Local · Your library") {
		folioWindow = handle
		return 0
	}
	return 1
})

func activate() {
	folioWindow = 0
	user.NewProc("EnumWindows").Call(findFolio, 0)
	if folioWindow != 0 {
		if mini, _, _ := user.NewProc("IsIconic").Call(folioWindow); mini != 0 {
			user.NewProc("ShowWindow").Call(folioWindow, 9)
		}
		if ok, _, _ := user.NewProc("SetForegroundWindow").Call(folioWindow); ok != 0 {
			return
		}
	}
	go browser()
}
