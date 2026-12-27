package main

import (
	"slices"
	"sync/atomic"
	"syscall"
	"unsafe"
)

const widgetWidth = 284
const widgetHeight = 194

var widget uintptr
var activeWidget atomic.Bool
var titles []string

type widgetFrame struct {
	source string
	lines  []string
}

var currentSource atomic.Value
var updates = make(chan widgetFrame, 1)
var gdi = syscall.NewLazyDLL("gdi32.dll")

func watchLibrary(h *host) {
	for {
		h.mu.Lock()
		signal, raw := h.changed, h.lib.Rows
		h.mu.Unlock()
		if activeWidget.Load() {
			source, _ := currentSource.Load().(string)
			updates <- widgetFrame{source, widgetLines(raw, source)}
			user.NewProc("PostMessageW").Call(trayHandle, refreshMessage, 0, 0)
		}
		<-signal
	}
}
func showWidget(h *host) {
	if !options.Widget {
		activeWidget.Store(false)
		titles = nil
		if widget != 0 {
			user.NewProc("ShowWindow").Call(widget, 0)
		}
		return
	}
	if widget == 0 {
		// WS_EX_LAYERED | WS_EX_TOOLWINDOW | WS_EX_NOACTIVATE
		instance, _, _ := syscall.NewLazyDLL("kernel32.dll").NewProc("GetModuleHandleW").Call(0)
		widget, _, _ = user.NewProc("CreateWindowExW").Call(0x8080080, ptr(str("FolioLocalTray")), ptr(str("Folio · Recent")), 0x80000000, 40, 60, widgetWidth, widgetHeight, 0, 0, instance, 0)
		if widget == 0 {
			warning = "Windows could not create the desktop widget."
			return
		}
	}
	last, _ := currentSource.Load().(string)
	currentSource.Store(options.Source)
	if !activeWidget.Swap(true) || last != options.Source {
		h.mu.Lock()
		raw := h.lib.Rows
		h.mu.Unlock()
		titles = widgetLines(raw, options.Source)
	}
	paintWidget()
	user.NewProc("ShowWindow").Call(widget, 4)
}
func widgetMessage(m uint32, w, l uintptr) uintptr {
	switch m {
	case 0x201:
		user.NewProc("ReleaseCapture").Call()
		user.NewProc("SendMessageW").Call(widget, 0xA1, 2, l)
		return 0
	case 0x205:
		if options.Source == "" {
			activate()
		} else if len(titles) > 0 && titles[0] == missingSource {
			go openURL(origin + "/#settings")
		} else {
			go openURL(origin + "/#widget/" + options.Source)
		}
		return 0
	case 0x10:
		user.NewProc("ShowWindow").Call(widget, 0)
		return 0
	}
	v, _, _ := user.NewProc("DefWindowProcW").Call(widget, uintptr(m), w, l)
	return v
}
func widgetUpdate() {
	var next []string
	select {
	case data := <-updates:
		if data.source != options.Source {
			return
		}
		next = data.lines
	default:
		return
	}
	if activeWidget.Load() && !slices.Equal(titles, next) {
		titles = next
		paintWidget()
	}
}

// Draw an antialiased glyph mask, then composite the rounded background with
// independent per-pixel alpha. Never apply opacity to the whole window.
func paintWidget() {
	const W, H = widgetWidth, widgetHeight
	dc, _, _ := gdi.NewProc("CreateCompatibleDC").Call(0)
	if dc == 0 {
		return
	}
	defer gdi.NewProc("DeleteDC").Call(dc)
	bmi := [11]int32{40, W, -H, 32<<16 | 1}
	var bits *[W * H]uint32
	bmp, _, _ := gdi.NewProc("CreateDIBSection").Call(dc, uintptr(unsafe.Pointer(&bmi)), 0, uintptr(unsafe.Pointer(&bits)), 0, 0)
	if bmp == 0 {
		return
	}
	defer gdi.NewProc("DeleteObject").Call(bmp)
	old, _, _ := gdi.NewProc("SelectObject").Call(dc, bmp)
	defer gdi.NewProc("SelectObject").Call(dc, old)
	clear(bits[:])
	gdi.NewProc("SetBkMode").Call(dc, 1)
	gdi.NewProc("SetTextColor").Call(dc, 0xffffff)
	draw := func(y, height, weight int, title string) {
		font, _, _ := gdi.NewProc("CreateFontW").Call(uintptr(-height), 0, 0, 0, uintptr(weight), 0, 0, 0, 1, 0, 0, 4, 0, ptr(str("Segoe UI")))
		prev, _, _ := gdi.NewProc("SelectObject").Call(dc, font)
		rect := [4]int32{22, int32(y), W - 22, int32(y + 28)}
		user.NewProc("DrawTextW").Call(dc, ptr(str(title)), ^uintptr(0), uintptr(unsafe.Pointer(&rect)), 0x8824)
		gdi.NewProc("SelectObject").Call(dc, prev)
		gdi.NewProc("DeleteObject").Call(font)
	}
	heading := "Folio   /   Recent notes"
	if options.Source != "" {
		heading = "Folio   /   Linked"
	}
	draw(13, 18, 650, heading)
	if len(titles) == 0 {
		draw(55, 15, 450, "No notes yet")
	}
	for i, t := range titles {
		draw(50+i*32, 16, 500, t)
	}
	gdi.NewProc("GdiFlush").Call()
	var coverage [W * H]int
	for i, p := range bits {
		coverage[i] = int(p & 255)
	}
	for i, f := range coverage {
		x, y := i%W, i/W
		a := options.Opacity * 255 / 100
		dx, dy := max(0, 24-x, x-W+25), max(0, 24-y, y-H+25)
		if dx*dx+dy*dy > 576 {
			a = 0
		}
		if x > 0 && x < W-1 && y > 0 && y < H-1 {
			a = max(a, max(coverage[i+1], coverage[i-1], coverage[i-W], coverage[i+W])*2/3)
		}
		a = a + (255-a)*f/255
		channel := func(bg, fg int) uint32 { return uint32((bg*(a-f) + fg*f) / 255) }
		r, g, b := 245, 245, 249
		if y < 45 {
			r, g, b = 205, 191, 255
		}
		bits[i] = uint32(a)<<24 | channel(29, r)<<16 | channel(27, g)<<8 | channel(40, b)
	}
	size, zero := point{W, H}, point{}
	blend := [4]byte{0, 0, 255, 1}
	user.NewProc("UpdateLayeredWindow").Call(widget, 0, 0, uintptr(unsafe.Pointer(&size)), dc, uintptr(unsafe.Pointer(&zero)), 0, uintptr(unsafe.Pointer(&blend)), 2)
}
