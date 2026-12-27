package main

import (
	"reflect"
	"testing"
)

func TestLaunchShortcut(t *testing.T) {
	for _, a := range []struct {
		mods, key int
		good      bool
	}{
		{3, 78, true}, {6, 32, true}, {0, 0, true}, {4, 65, false}, {0, 70, false}, {1, 115, false}, {2, 123, false}, {3, 0, false}, {2, 999, false}, {24, 65, false},
	} {
		if (desktopOptions{Mods: a.mods, Key: a.key, Widget: true, Opacity: 80}).valid() != a.good {
			t.Errorf("wrong shortcut result for %+v", a)
		}
	}
	for _, n := range []int{-1, 0, 50, 100, 101} {
		if (desktopOptions{Opacity: n}).valid() != (n >= 0 && n <= 100) {
			t.Error(n)
		}
	}
}
func TestRecentWidget(t *testing.T) {
	got := recentTitles([]byte(`{"entries/5":{"title":"Visible","updatedAt":302},"entries/3":{"title":"Other","updatedAt":101},"entries/2":{"title":"Archived","archived":1},"entries/4":{"title":"Old","bundleId":23},"bundles/23":{"parentId":31},"bundles/31":{"archived":1},"private/7":{"title":"Hidden"}}`))
	if !reflect.DeepEqual(got, []string{"Visible", "Other"}) {
		t.Fatal(got)
	}
}
func TestBadDesktopPreferences(t *testing.T) {
	h := fresh(t)
	if v := run(h.handler(true), request(true, "POST", "desktop", "", `{"key":80,"mods":0,"opacity":88}`, "")); v.Code != 400 {
		t.Fatal(v.Code)
	}
	if v := run(h.handler(false), request(false, "GET", "desktop", "", "", "")); v.Code == 200 {
		t.Fatal("desktop preferences exposed")
	}
}

func TestWidgetSources(t *testing.T) {
	for _, bad := range []string{"private/77", "entries/-1", "bundles/0", "entries/1?2", "bundles/09"} {
		if (desktopOptions{Source: bad}).valid() {
			t.Error("invalid", bad)
		}
	}
	raw := []byte(`{"entries/1":{"type":"note","title":"Idea","body":"A line","bundleId":4},"entries/2":{"type":"checklist","title":"Trip","bundleId":4},"checklist_items/3":{"entryId":2,"text":"Bag","isComplete":1},"checklist_items/5":{"entryId":2,"text":"Tickets","isComplete":0},"bundles/4":{},"bundles/8":{"archived":1},"entries/9":{"type":"note","title":"Hidden","bundleId":8},"private/3":{"title":"Secret"}}`)
	for source, want := range map[string][]string{"entries/1": {"Idea", "A line"}, "entries/2": {"Trip", "□  Tickets", "✓  Bag"}, "entries/9": {missingSource}, "entries/11": {missingSource}, "bundles/4": {"Idea"}, "bundles/8": {missingSource}} {
		if !(desktopOptions{Source: source}).valid() || !reflect.DeepEqual(widgetLines(raw, source), want) {
			t.Error(source, widgetLines(raw, source))
		}
	}
}
