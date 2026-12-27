# Folio Local 2.5.4

## Keep your offline notes

Back up both devices before updating. Quit the existing Windows copy from the system tray. Keep the same Windows account, data folder and installation path. Replace Folio.exe and install the signed Android APK over your existing app. Do not uninstall, clear app storage or import your existing notes again.

The Windows app keeps its library on the PC while your phone is away. Wait for Saved on PC before quitting. Android saves locally too. Open both copies on the same trusted network. Let them catch up automatically, or use Settings → Connect PC → Sync now. The PC now distinguishes a stored pairing from recent contact and confirmation of its current library revision. Private data uses a separate encrypted exchange. Files and reminders stay on the phone.

If reconnection fails, choose Pair phone on Windows and Pair again on Android. Choose the shared Wi-Fi or hotspot adapter and photograph the new code in Folio. If necessary, allow the current Folio.exe through Windows Firewall for your trusted private network. The phone uses TCP 37842 and optional discovery uses UDP 37842. Avoid guest networks that isolate clients. Never post the pairing link or QR.

First connection now keeps both sets of records when unrelated libraries reuse IDs. Identical records coalesce and conflicting copies can appear separately. For existing pairs the last common snapshot is used to reconcile offline changes. Check for a PC copy if you edited the same passage. Ordinary sync still has a 16 MiB limit.

Android version code 32. Windows x64 portable, unsigned.

## Previous release notes

# Folio Local for Android and Windows

## Folio 2.5.1

Close the previous Windows host using Quit Folio in the system tray. Extract the Windows ZIP to a permanent folder and run Folio.exe. Re-enable Start at sign-in if you changed the folder. Back up your Android library before installing the signed update over your existing copy. Local sync and the existing note database are unchanged.

### Stacks and colors

Tap the layout control under the Home search box to switch between the dashboard and the compact stack list. Open a stack by its title, hold it to manage it, or use the circular plus for a new entry. Each new empty stack gets a General tag with a randomly chosen unused color. A ring shows each distinct tag color once, even if two tags share the same color. Older stacks keep their own tags. Untagged stacks have a neutral ring. The dashboard setup example includes additional tags for sample workflows.

Select All to clear the tag filter. Notes with tags take on a soft tint. Android Settings → Theme and Windows Library settings → Appearance have separate controls for the page background and accent. Text follows the page contrast. The old Glass palette falls back to Balanced.

### Drawing

Use Move to select an object and the lock button to protect it. With nothing selected, lock the objects already on the board. Keep drawing, erasing or moving the other objects. Open the lock menu with no selection to release one or all protected objects. Changing locks clears the undo history for that board session to prevent undo from altering protected objects.

Choose Erase and adjust the diameter slider. A preview shows the affected area. Drag through unlocked ink to cut gaps. Undo restores the previous paths. Select text and images with Move to delete them. Each drawing remembers the eraser setting.

### Android home screen

Choose Settings → Dashboard → To-do reset or Settings → Home screen widgets. Keep Forever includes earlier dated tasks. Refresh Every Day shows only the current day. Both use local time. Switching modes leaves the saved rows intact. A widget attached to a specific checklist includes that checklist's tasks regardless of due date.

Choose Source during widget placement or edit an installed widget in Settings → Home screen widgets. Create an item and choose its destination or pick a matching source. To-do supports checklists, Notes supports a note or stack, Progress supports a tracker, Activity supports a tracker or stack, and Score supports a tracker with a goal or a stack. Use the title to open a linked item. If the source disappears, tap the relink prompt. Only ordinary, active content is eligible.

### Reading and editing

Scroll down to tuck the controls away, then scroll up to bring them back. The action threshold is 10 dp on Android. On Android, swipe a note card right to pin or unpin and left to request deletion. Confirm before deleting. In board view, horizontal scrolling belongs to the columns. Hold a board card for its actions. On PC, hover over a card or focus it with the keyboard for Pin and Delete. Select Apple Style under Font and motion on Android or Appearance on PC. The bundled font is Inter under the SIL Open Font License. Apple browsers can use the system font.

### Shortcuts and widgets

Windows Library settings → Global shortcut & desktop widget lets you record a combination like Ctrl + Alt + N or Ctrl + Shift + Space. Choose Save changes. Clear shortcut and save to remove it. Windows handles the shortcut while Folio runs in the system tray. Start at sign-in keeps it available after restarting Windows. An active Folio browser window is restored when detected. If another tab hides the editor title, the shortcut can open a fresh tab. Avoid reserved shortcuts. Settings are per Windows account under HKCU\Software\Folio Local.

Choose Show desktop widget. Select Recent notes, a stack of notes, an individual note or a checklist. You can also create a note or checklist in a stack. Recent notes shows up to four titles. A fixed item shows its title and up to three lines or tasks. Only choose content you are comfortable displaying on your desktop. Private and archived items are excluded. Drag the text to move the widget. Right-click to edit a linked source in Folio or to open settings if the link is missing. At zero opacity the background is click-through. Use the settings dialog to hide it. On Android choose Settings → Home screen widgets, select an installed widget and move Background opacity. Changes apply when you release the slider. Adjust the text color or increase opacity for busy wallpapers.

Your existing local library and pairing remain in place. Use the tray icon to open Folio or quit. Library settings → Start at sign-in switches automatic startup on or off for this Windows account. Use Settings → Connect PC → Auto-launch on Android to start the paired device service after unlock. It has an ongoing notification. Android and manufacturer battery restrictions can still delay it.

### Private

Update both devices to 2.5.1 before creating private stacks or tags. Older versions only understand private pages. Existing private pages are still available, initially without a stack.

After unlocking, create a stack. On Android, hold a row to manage it and use the tag control to edit labels. On PC, use the pencil by a stack or tag. Tap a tag to filter. New notes and drawings inherit the open stack and selected filter. Choose a stack inside a page and toggle multiple tags. Moving a page clears tags that belong to the previous stack. Removing a stack leaves its pages in the main Private view.

The regular database is unchanged. Private stack and tag metadata use the same encrypted record format and sync endpoint as private pages. The public editor, widgets, search and normal exports have no access to those fields.

Open Settings → Private on Android or Library settings → Private on Windows. Pair your devices before first use. Create the passcode once, allow sync to finish, then open Private on the second device. If you see setup on the second device, go back and use Connect PC → Sync now before reopening. Two independently created private libraries have different keys and cannot merge. Use a long unique passphrase. Even though six characters are accepted, a short PIN offers limited protection against offline guessing. There is no passcode reset.

Private notes and drawings use Web Crypto AES-256-GCM with random 96-bit IVs and a passcode-derived key using PBKDF2-HMAC-SHA256, a 128-bit salt and 600,000 iterations. On supported Android devices an optional biometric prompt unlocks a copy of that key protected by Android Keystore. Ordinary notes remain in the existing database. Encrypted private records use a separate endpoint under the paired TLS connection. They do not appear in search, widgets or ordinary exports. The two devices can transfer ciphertext while locked. The local host can see ciphertext sizes, record identifiers and change activity. Only use a trusted PC. These measures cannot protect an unlocked session on a compromised device.

Wait for Saved before leaving. Private locks when hidden or after three minutes without interaction. Reopen a private page to see a remote edit. Concurrent private edits are kept as separate pages. Avoid large imports. The private snapshot has its own 16 MiB transfer limit including encryption overhead. Keep a secure backup of the entire PC data folder while the host is stopped. It includes device credentials, ordinary notes and the encrypted private library.

### Editing and motion

Stack rows spring into place and the ring sweeps through the tag colors clockwise. The same effect applies to Private stacks. Android briefly highlights the newest character in notes and checklist fields. Reduced motion skips these effects.

Android Settings → Font and motion and Windows Library settings → Appearance include Smooth, Quick and Reduced. Select text or place the cursor before tapping a format. The quotation tool highlights a passage and angle brackets apply inline code styling. Formatting uses existing text fields, including Markdown bold, inline tags and list prefixes. Older releases can display new markup literally, so update both devices.

## Direct Wi-Fi sync

Back up the phone before installing the signed update. Previous online pairing is ignored. Existing phone notes remain. For any changes found only in the old browser app, export synced records from its Library settings before switching. The old service is separate and its contents are untouched.

1. Extract the Windows x64 ZIP and launch Folio.exe. The PC editor opens in your browser on http://127.0.0.1:37841/. Leave Folio running in the system tray.
2. Connect both devices to one private Wi-Fi network or hotspot. Allow Folio on private networks in Windows Firewall.
3. Select Pair phone in the PC editor. On Android choose Settings → Connect PC → Photograph QR code. Check the address and confirm. Pair an empty PC first if all your notes are on Android. Importing synced records adds separate copies.
4. Notes and canvases update automatically while open. Independent edits are combined. Look for a second copy if both devices replace the same text. Reopening the app checks for changes. Android may delay background work.

The PC stores a readable local copy. Keep the PC protected. Transfer uses pinned TLS on the local network. Sync covers up to 16 MiB of notes, drawings, tasks, stacks, tags and tracker records. Standalone files, reminders and preferences stay on the phone. See the setup guide in the Windows ZIP or folio-local/README.md in the source archive.

Open this folder in VS Code or Android Studio. Use JDK 17 or 21, Android SDK 35, build tools 35.0.0 and an Android 8.0+ device. Set ANDROID_HOME to the SDK location. The wrapper downloads Gradle and dependencies on first build.

From PowerShell run

    .\gradlew.bat -PpreviewInstall assembleDebug testDebugUnitTest

From Git Bash run

    bash gradlew -PpreviewInstall assembleDebug testDebugUnitTest

The APK appears in app/build/outputs/apk/debug/. The preview package com.foliospace.preview has separate storage. Both apps are labelled Folio. Omit -PpreviewInstall to use the original com.foliospace application ID. Use your existing local signing key for updates. Back up data before switching builds. A signature mismatch can block an update. Uninstalling an app removes its local data.

## Folio 2.5.1

See PLAN.md for the controls, upgrade guidance and device checks. The release uses version code 29. No database version change is needed for 2.5.1. Stack appearance, crop and layout preferences are included in library backups.

The automated Android tests run under Robolectric. WidgetTest covers launcher actions and writes square and resized widget renders. ReuseTest measures repeat navigation reads. VisualTest seeds local sample data and writes rendered screens to app/build/reports. To rerun the checks and assemble an unsigned release use

    bash gradlew testDebugUnitTest assembleRelease

The signed APK is provided separately. The source archive excludes private signing keys, SDKs, generated build files and local configuration.

The original HTML remains a design reference. The offline drawing surface is bundled in app/src/main/assets/studio.html. The Android app uses Kotlin, Compose and Room. Automated tests use Robolectric API 34. Device testing is still needed for permissions, drawing, notifications, recording and storage providers.



### Visual resources

The launcher and desktop icons use the yellow grid, paper and checkmark from 2.4.1. The in-app controls keep their classic glyphs. The newer Entertainment cover is retained. The local file named unicons.js now contains the classic SVG paths and supplemental controls. Android and Windows share the canvas tests and the Private authentication and editing code. Run the Python tests under folio-local/tests with Playwright and Chromium installed. Set CHROMIUM to your Chromium executable if needed.
