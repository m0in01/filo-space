package main

import (
	"encoding/json"
	"io"
	"net/http"
	"sort"
	"strconv"
	"strings"
)

type desktopOptions struct {
	Source  string `json:"source"`
	Mods    int    `json:"mods"`
	Key     int    `json:"key"`
	Widget  bool   `json:"widget"`
	Opacity int    `json:"opacity"`
}

func (d desktopOptions) valid() bool {
	if d.Source != "" {
		kind, raw, ok := strings.Cut(d.Source, "/")
		id, err := strconv.ParseUint(raw, 10, 53)
		if !ok || (kind != "entries" && kind != "bundles") || err != nil || id == 0 || strconv.FormatUint(id, 10) != raw {
			return false
		}
	}
	if d.Opacity < 0 || d.Opacity > 100 {
		return false
	}
	m, k := d.Mods, d.Key
	if k == 0 {
		return m == 0
	}
	// Never intercept ordinary typing or Windows navigation shortcuts.
	if m < 1 || m > 15 || m == 4 || k == 123 || m == 1 && k == 115 || m == 1 && k == 32 || m == 2 && k == 32 {
		return false
	}
	return k >= 65 && k <= 90 || k >= 48 && k <= 57 || k == 32 || k >= 112 && k <= 135 || k >= 96 && k <= 105 || k >= 186 && k <= 192 || k >= 219 && k <= 222 || k >= 37 && k <= 40 || k == 13
}
func desktopAPI(w http.ResponseWriter, r *http.Request) {
	var next *desktopOptions
	if r.Method == "POST" {
		data, err := io.ReadAll(http.MaxBytesReader(w, r.Body, 1024))
		if err != nil || json.Unmarshal(data, &next) != nil || next == nil || !next.valid() {
			w.WriteHeader(400)
			return
		}
	}
	d, status := configure(next)
	json.NewEncoder(w).Encode(object{"supported": hasTray, "settings": d, "warning": status})
}

func recentTitles(raw json.RawMessage) []string { return widgetLines(raw, "") }

const missingSource = "Source unavailable · Right-click to relink"

func widgetLines(raw json.RawMessage, source string) []string {
	type row struct {
		Title, Type, Body, Text                 string
		EntryID, Position, IsComplete           int64
		UpdatedAt, Archived, BundleID, ParentID int64
	}
	var rows map[string]row
	if json.Unmarshal(raw, &rows) != nil {
		return nil
	}
	visible := func(parent int64) bool {
		for i := 0; parent != 0 && i < 100; i++ {
			b, ok := rows["bundles/"+strconv.FormatInt(parent, 10)]
			if !ok || b.Archived != 0 {
				return false
			}
			parent = b.ParentID
		}
		return parent == 0
	}
	stack := int64(0)
	if source != "" {
		v, ok := rows[source]
		unavailable := []string{missingSource}
		if !ok || v.Archived != 0 {
			return unavailable
		}
		prefix, n, _ := strings.Cut(source, "/")
		id, _ := strconv.ParseInt(n, 10, 64)
		if prefix == "bundles" {
			if !visible(id) {
				return unavailable
			}
			stack = id
		} else {
			if prefix != "entries" || !visible(v.BundleID) || (v.Type != "note" && v.Type != "checklist") {
				return unavailable
			}
			out := []string{strings.TrimSpace(strings.ReplaceAll(v.Title, "\x00", ""))}
			if out[0] == "" {
				out[0] = "Untitled"
			}
			if v.Type == "note" {
				for _, line := range strings.Split(v.Body, "\n") {
					if line = strings.TrimSpace(strings.ReplaceAll(line, "\x00", "")); line != "" {
						out = append(out, line)
					}
					if len(out) == 4 {
						break
					}
				}
			} else {
				tasks := []row{}
				for k, t := range rows {
					if strings.HasPrefix(k, "checklist_items/") && t.EntryID == id {
						tasks = append(tasks, t)
					}
				}
				sort.Slice(tasks, func(i, j int) bool {
					a, b := tasks[i], tasks[j]
					if a.IsComplete != b.IsComplete {
						return a.IsComplete < b.IsComplete
					}
					if a.Position == b.Position {
						return a.Text < b.Text
					}
					return a.Position < b.Position
				})
				for _, t := range tasks {
					prefix := "□  "
					if t.IsComplete != 0 {
						prefix = "✓  "
					}
					out = append(out, prefix+strings.ReplaceAll(t.Text, "\x00", ""))
					if len(out) == 4 {
						break
					}
				}
			}
			return out
		}
	}
	list := []row{}
	for k, v := range rows {
		if !strings.HasPrefix(k, "entries/") || v.Archived != 0 || !visible(v.BundleID) {
			continue
		}
		if stack != 0 && (v.BundleID != stack || v.Type != "note") {
			continue
		}
		list = append(list, v)
	}
	sort.Slice(list, func(i, j int) bool {
		if list[i].UpdatedAt == list[j].UpdatedAt {
			return list[i].Title < list[j].Title
		}
		return list[i].UpdatedAt > list[j].UpdatedAt
	})
	out := []string{}
	for _, v := range list {
		name := strings.TrimSpace(strings.ReplaceAll(v.Title, "\x00", ""))
		if name == "" {
			name = "Untitled"
		}
		out = append(out, name)
		if len(out) == 4 {
			break
		}
	}
	return out
}
