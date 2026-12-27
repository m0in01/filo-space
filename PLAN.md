# Folio Local 2.5.4

## Keep your offline notes

Back up both devices before updating. Quit the existing Windows copy from the system tray. Keep the same Windows account, data folder and installation path. Replace Folio.exe and install the signed Android APK over your existing app. Do not uninstall, clear app storage or import your existing notes again.

The Windows app keeps its library on the PC while your phone is away. Wait for Saved on PC before quitting. Android saves locally too. Open both copies on the same trusted network. Let them catch up automatically, or use Settings → Connect PC → Sync now. The PC now distinguishes a stored pairing from recent contact and confirmation of its current library revision. Private data uses a separate encrypted exchange. Files and reminders stay on the phone.

If reconnection fails, choose Pair phone on Windows and Pair again on Android. Choose the shared Wi-Fi or hotspot adapter and photograph the new code in Folio. If necessary, allow the current Folio.exe through Windows Firewall for your trusted private network. The phone uses TCP 37842 and optional discovery uses UDP 37842. Avoid guest networks that isolate clients. Never post the pairing link or QR.

First connection now keeps both sets of records when unrelated libraries reuse IDs. Identical records coalesce and conflicting copies can appear separately. For existing pairs the last common snapshot is used to reconcile offline changes. Check for a PC copy if you edited the same passage. Ordinary sync still has a 16 MiB limit.

Android version code 32. Windows x64 portable, unsigned.

## Previous release notes

# Folio Local 2.5.1

This update restores the yellow grid checkmark icon from 2.4.1 on both platforms. StackScreen.kt, Layers.kt and MainActivity.kt add staggered spring entrances and a clockwise ring sweep. PrivateStacks.kt and PrivateActivity.kt use the same entrance and motion preferences. FlowMotion.kt restores the brief last-character pulse. The desktop implementation lives in prism.js, app.js and private.js. CHANGES.txt compares against 2.5.0. The Android application ID remains com.foliospace. Version code is 29. The desktop download is a Windows x64 portable build with no publisher signature.

## Earlier 2.5.0 changes before this icon and motion update

Paths below are relative to filo_space/app/src/main. Kotlin files are under java/com/foliospace. Web paths are relative to folio-local/public. The source archive contains the complete per-file comparison in CHANGES.txt.

1. **Restore the solid interface.** MainActivity.kt restores the 2.0.0 Mark paths, filled glyph set and navigation styling. The Private control has an additional lock glyph. FlowMotion.kt, Layers.kt and ListMotion.kt retain tap, list and scroll feedback without sampling the background. Removed Glass.kt, FrostedStack.kt, Unicons.kt and res/drawable/folio_grid.xml. Restored res/drawable/folio_mark.xml, res/mipmap-anydpi-v26/folio_icon.xml, res/mipmap-anydpi-v26/ic_launcher.xml and assets/mark.svg. Desktop uses mark.svg, favicon.ico, index.html, style.css, prism.css, prism.js, unicons.js, app.js, folio-local/folio.ico and icon_windows_amd64.syso. Classic paths are supplemented for controls introduced after 2.0.0. The optional dashboard, Entertainment photo and existing note modes remain. Use the layout switch under search for the compact stack list.
2. **Rings, filters and tints.** StackScreen.kt, MainActivity.kt, data/FolioDao.kt and data/FolioRepository.kt implement grouped rows, quick-add, tag filters and a random General tag in the new-stack transaction. The indicator deduplicates colors and assigns each a 360/N degree arc. Existing untagged stacks use a neutral ring. Duplicating a tagged stack preserves its tags. Templates can include workflow tags. Web files are app.js, prism.js, prism.css and style.css.
3. **Separate accent, background and text.** MainActivity.kt, Layers.kt, app.js, style.css and the Private theme in private.js and private.css separate readable page colors from selected controls. Old Glass dashboard preferences fall back to Balanced. Existing custom colors are retained.
4. **Private.** PrivateActivity.kt, PrivateStacks.kt, StackScreen.kt and MainActivity.kt share the Compose list, row, card, tag manager, filters, sorting and tag matching. Private uses an authenticated, in-memory projection. Names, page content and tag assignments remain in the encrypted store. The Android assets and web versions of private.html, private.js, private.css, prism.js, prism.css and unicons.js handle authentication, persistence and the desktop view. The editor and storage adapters remain distinct so private pages never enter Room, public search or widget choices. Private supports notes and drawings. It does not gain public-only boards, nested groups or checklist editors. Removing a private stack leaves the pages in Private.
5. **Flat typing.** FlowMotion.kt, Layers.kt, MainActivity.kt and the web styles and editor scripts remove the animated typing strip and focus glow. The ordinary cursor and focus border remain.
6. **Canvas.** Android assets/studio.html, assets/private-studio.html and web studio.html use per-object protection, a continuous swept eraser and a live diameter preview. Freehand strokes are split at intersections. Curved paths are sampled into short line segments. Text and images use selection and deletion. Changing locks resets the canvas undo history so a subsequent undo cannot change a locked object.
7. **Day rollover.** MainActivity.kt, Widgets.kt, WidgetDialog.kt and TaskRows.kt use a single rollover preference. Refresh Every Day limits Today to the current local day. Keep Forever includes earlier dated tasks. No task rows are deleted at midnight. Linked checklists always include all of their tasks. Android date and boot refreshes use the same selection.
8. **Widget linking.** WidgetSource.kt, WidgetDialog.kt, Widgets.kt, TaskRows.kt, MainActivity.kt, data/FolioDao.kt, AndroidManifest.xml, res/layout/widget_relink.xml, res/drawable/relink_background.xml and the five res/xml/folio_* provider definitions for tasks, notes, progress, heat and score cover placement, editing, source types, updates and recovery. Android uses one mapping per widget. Windows uses desktop.go, widget_windows.go, public/app.js and public/style.css for its single desktop widget. It can display recent titles, notes in a stack, a note or a checklist. Right-click opens a linked item in the editor. Inline checkoff on the widget is Android-specific.

## Data and upgrade

Back up your library and install the signed APK over your existing Folio install. Quit the old PC host in the system tray before extracting the Windows files. The pairing and local library stay in place. No Room migration was added. The database remains at version 7. The existing tag table stores the General tag. Private uses the existing encrypted records. Board JSON stores the optional locked flag and eraser diameter. Android stores source and stackId under widget_<appWidgetId> and rollover under folio_preferences. Windows keeps the source key in its existing per-user desktop settings.

## Build and checks

From filo_space use JDK 17 or 21, Android SDK 35 and Gradle 8.13 via the supplied wrapper.

    bash gradlew testDebugUnitTest assembleRelease

Source builds need your own signing key. This release was built with an offline dependency cache and a local Robolectric SDK directory. Android test changes are in ActionTest.kt, DashboardTest.kt, LatencyTest.kt, VisualTest.kt and StackSourceTest.kt under app/src/test/java/com/foliospace.

From folio-local use Go 1.23 or newer. In a Unix shell run

    go test -count=1 ./...
    CGO_ENABLED=0 GOOS=windows GOARCH=amd64 go build -trimpath -ldflags="-H=windowsgui -s -w" -o Folio.exe .

With Python, Playwright and Chromium installed, run these in the source tree on Linux with Folio closed. Set CHROMIUM to the Chromium executable if needed. The desktop test uses a temporary library on the usual ports. Its Windows preferences adapter is simulated.

    python tests/canvas.py
    python tests/private_stacks.py
    python tests/desktop.py

## Verification results

These checks used isolated test data.

- Android assembleRelease and release lint passed. All 81 Android tests passed with zero failures, errors or skips. The test now checks the scheduled refresh. All 15 bundled assets match the source. Gradle and Android API deprecation warnings remain.
- The 11 Go tests passed. The Windows x64 GUI build cross-compiled with CGO disabled.
- A fresh local host passed the Chromium desktop workflow for editing, tag changes, color independence, source selection and opening a linked checklist. The Private browser checks covered authentication, encryption, tag grouping, filtering, pinning, deleting and the Android bridge protocol.
- For each of the three drawing surfaces, a fast vertical swipe left a centered gap equal to the 30-unit diameter across a horizontal stroke. The locked stroke was unchanged. Undo and redo restored the correct object counts.
- The Android glyph block matches the 2.0.0 archive except for the additional Private control and Kotlin visibility. The launcher drawables now match 2.4.1.
- The Android animation test advances the Compose clock in frames and measures the arc drawn in a test stack header. It checks for a partial sweep during navigation, a complete ring after settling, and no replay on title editing or with Reduced motion. The first test advanced the clock without letting the new page render and captured the previous full ring. Frame-by-frame synchronization fixed the test. The desktop check observes all five arcs on entry and no replay during filtering. The desktop icon dictionary includes the original 2.0.0 paths.

## Device checks still needed

Robolectric and Chromium cannot measure frame pacing on a physical phone. Launcher resizing, battery restrictions, overnight rollover, biometric unlock, Wi-Fi pairing with two physical devices, Windows tray startup, registry persistence, hotkeys and native desktop drawing still need real-device checks. Keep a backup until you have confirmed your normal workflow.
