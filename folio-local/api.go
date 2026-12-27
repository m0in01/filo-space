package main

import (
	"bytes"
	"encoding/json"
	"io"
	"net/http"
	"strconv"
	"strings"
	"time"
	"unicode/utf8"
)

const limit = 16 << 20

type object = map[string]any
type snapshot struct {
	Rev  int64           `json:"rev"`
	Rows json.RawMessage `json:"rows"`
}

func (h *host) api(w http.ResponseWriter, r *http.Request, local bool) {
	w.Header().Set("Content-Type", "application/json")
	if local {
		w.Header().Set("X-Folio-Host", "local-v1")
	}
	respond := func(data any) { enc := json.NewEncoder(w); enc.SetEscapeHTML(false); enc.Encode(data) }
	route := r.Method + " " + r.URL.Path
	if local && (route == "GET /v1/desktop" || route == "POST /v1/desktop") {
		desktopAPI(w, r)
		return
	}
	secret, _ := strings.CutPrefix(r.Header.Get("Authorization"), "Bearer ")
	if !strings.HasPrefix(r.Header.Get("Authorization"), "Bearer ") {
		secret = ""
	}
	var priv struct {
		Rev int64
		Box json.RawMessage
	}
	if route == "PUT /v1/private" {
		h.mu.Lock()
		allowed := local || match(secret, h.lib.PhoneHash)
		h.mu.Unlock()
		if !allowed {
			w.WriteHeader(401)
			return
		}
		priv.Rev = -1
		data, err := io.ReadAll(http.MaxBytesReader(w, r.Body, limit-128))
		if err != nil {
			w.WriteHeader(413)
			return
		}
		var b struct {
			Salt, Proof string
			Items       map[string]string
		}
		if json.Unmarshal(data, &priv) != nil || priv.Rev < 0 || json.Unmarshal(priv.Box, &b) != nil || len(b.Salt) != 24 || b.Proof == "" || b.Items == nil {
			w.WriteHeader(400)
			return
		}
	}
	var next snapshot
	if route == "PUT /v1/library" {
		// Do not hold the library lock while reading the request body.
		h.mu.Lock()
		allowed := local || match(secret, h.lib.PhoneHash)
		h.mu.Unlock()
		if !allowed {
			w.WriteHeader(401)
			return
		}
		raw, err := io.ReadAll(http.MaxBytesReader(w, r.Body, limit))
		if err != nil {
			w.WriteHeader(413)
			return
		}
		next.Rev = -1
		if !utf8.Valid(raw) || json.Unmarshal(raw, &next) != nil || next.Rev < 0 || !valid(next.Rows) {
			w.WriteHeader(400)
			return
		}
		if len(next.Rows) > limit-64 {
			w.WriteHeader(413)
			return
		}
	}
	h.mu.Lock()
	defer h.mu.Unlock()
	commit := func(v library) bool {
		if err := h.save(v); err != nil {
			w.WriteHeader(507)
			return false
		}
		return true
	}
	if local {
		switch route {
		case "GET /v1/startup", "POST /v1/startup":
			if r.Method == "POST" {
				err := startup(r.URL.Query().Get("enable") == "1")
				if err != nil {
					w.WriteHeader(500)
					return
				}
			}
			respond(object{"supported": hasTray, "enabled": enabled()})
			return
		case "POST /v1/invite":
			code := random()
			h.inviteHash = digest([]byte(code))
			h.expiry = time.Now().Add(5 * time.Minute)
			respond(object{"pin": h.pin, "invite": code, "expires": h.expiry.UnixMilli(), "adapters": addresses(), "port": port})
			return
		case "GET /v1/status":
			var expires int64
			if time.Now().Before(h.expiry) {
				expires = h.expiry.UnixMilli()
			}
			recent := !h.lastPhone.IsZero() && time.Since(h.lastPhone) < 50*time.Second && h.lib.PhoneHash != ""
			respond(object{"paired": h.lib.PhoneHash != "", "expires": expires, "rev": h.lib.Rev, "online": recent, "caughtUp": recent && h.confirmedRev == h.lib.Rev})
			return
		case "POST /v1/revoke":
			state := h.lib
			state.PhoneHash = ""
			if !commit(state) {
				return
			}
			h.lastPhone = time.Time{}
			h.confirmedRev = -1
			h.inviteHash = ""
			h.expiry = time.Time{}
			respond(object{"ok": true})
			return
		}
	} else if route == "POST /v1/pair" {
		if !time.Now().Before(h.expiry) || !match(secret, h.inviteHash) {
			w.WriteHeader(401)
			return
		}
		token := random()
		state := h.lib
		state.PhoneHash = digest([]byte(token))
		if !commit(state) {
			return
		}
		h.lastPhone = time.Time{}
		h.confirmedRev = -1
		h.inviteHash = ""
		h.expiry = time.Time{}
		respond(object{"token": token, "id": h.lib.ID})
		return
	} else if !match(secret, h.lib.PhoneHash) {
		w.WriteHeader(401)
		return
	}

	known := r.Header.Get("X-Revision")
	// A redeemed code alone cannot establish that the phone applied a revision.
	if !local && (route == "GET /v1/wait" || route == "GET /v1/library" || route == "PUT /v1/library") {
		h.lastPhone = time.Now()
		if route == "GET /v1/wait" && known == strconv.FormatInt(h.lib.Rev, 10) {
			h.confirmedRev = h.lib.Rev
		}
	}
	switch route {
	case "GET /v1/private":
		if known == strconv.FormatInt(h.lib.PrivateRev, 10) {
			w.WriteHeader(304)
			return
		}
		respond(object{"rev": h.lib.PrivateRev, "box": h.lib.Private})
	case "PUT /v1/private":
		if priv.Rev != h.lib.PrivateRev {
			w.WriteHeader(409)
			return
		}
		state := h.lib
		state.PrivateRev++
		state.Private = priv.Box
		if commit(state) {
			respond(object{"rev": state.PrivateRev})
		}
	case "PUT /v1/library":
		if next.Rev != h.lib.Rev {
			w.WriteHeader(409)
			return
		}
		state := h.lib
		state.Rows = next.Rows
		state.Rev++
		if commit(state) {
			respond(object{"rev": state.Rev})
		}
	case "GET /v1/wait":
		if known == strconv.FormatInt(h.lib.Rev, 10) {
			changed := h.changed
			h.mu.Unlock()
			select {
			case <-changed:
			case <-time.After(11 * time.Second):
			case <-r.Context().Done():
			}
			h.mu.Lock()
			if !local && !match(secret, h.lib.PhoneHash) {
				w.WriteHeader(401)
				return
			}
		}
		if known == strconv.FormatInt(h.lib.Rev, 10) {
			w.WriteHeader(304)
			return
		}
		respond(object{"rev": h.lib.Rev})
	case "GET /v1/library":
		if known == strconv.FormatInt(h.lib.Rev, 10) {
			w.WriteHeader(304)
			return
		}
		data := snapshot{h.lib.Rev, h.lib.Rows}
		h.mu.Unlock()
		defer h.mu.Lock()
		respond(data)
	default:
		w.WriteHeader(404)
	}
}

// Mirror the Android row format. Reject malformed imports, unknown tables,
// unsafe identifiers, dangling references and loops before replacing the file.
var columns = map[string]string{
	"bundles":         "id parentId title description color pinned archived createdAt updatedAt workflowTagId completionTagId",
	"entries":         "id bundleId type title body pinned archived createdAt updatedAt textSizeSp",
	"checklist_items": "id entryId text isComplete position createdAt completedAt dueAt",
	"tags":            "id bundleId name color position createdAt",
	"entry_tags":      "entryId tagId",
	"trackers":        "id bundleId name kind unit goal color createdAt",
	"tracker_logs":    "id trackerId value loggedAt note",
	"status_events":   "id entryId completed changedAt",
	"canvases":        "entryId objectsJson viewportX viewportY zoom updatedAt",
}

func id(v any) string {
	n, ok := v.(json.Number)
	if !ok {
		return ""
	}
	i, err := n.Int64()
	if err != nil || i <= 0 || i > 9007199254740991 {
		return ""
	}
	return n.String()
}
func valid(raw []byte) bool {
	var rows map[string]object
	dec := json.NewDecoder(bytes.NewReader(raw))
	dec.UseNumber()
	if dec.Decode(&rows) != nil || rows == nil {
		return false
	}
	links := map[string]string{"entryId": "entries", "parentId": "bundles", "bundleId": "bundles", "tagId": "tags", "trackerId": "trackers"}
	for k, row := range rows {
		table, _, _ := strings.Cut(k, "/")
		fields := strings.Fields(columns[table])
		if len(fields) == 0 || len(fields) != len(row) {
			return false
		}
		ids := []string{"id"}
		if table == "canvases" {
			ids = []string{"entryId"}
		}
		if table == "entry_tags" {
			ids = []string{"entryId", "tagId"}
		}
		name := table
		for _, field := range ids {
			v := id(row[field])
			if v == "" {
				return false
			}
			name += "/" + v
		}
		if k != name {
			return false
		}
		for _, field := range fields {
			v, ok := row[field]
			if !ok {
				return false
			}
			switch v.(type) {
			case string, json.Number, nil:
			default:
				return false
			}
			if ref := links[field]; ref != "" && v != nil && rows[ref+"/"+id(v)] == nil {
				return false
			}
		}
		if table == "entries" {
			switch row["type"] {
			case "note", "checklist", "numbered_list", "canvas":
			default:
				return false
			}
		}
		if table == "canvases" {
			s, ok := row["objectsJson"].(string)
			if !ok || len(s) > 12000000 {
				return false
			}
		}
	}
	seen := map[string]string{}
	for k := range rows {
		if !strings.HasPrefix(k, "bundles/") {
			continue
		}
		for key := k; key != ""; {
			if seen[key] == k {
				return false
			}
			if seen[key] != "" {
				break
			}
			seen[key] = k
			parent := rows[key]["parentId"]
			if parent == nil {
				break
			}
			key = "bundles/" + id(parent)
		}
	}
	return true
}
