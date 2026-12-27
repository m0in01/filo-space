# Folio Local 2.5.4

## Keep your offline notes

Back up both devices before updating. Quit the existing Windows copy from the system tray. Keep the same Windows account, data folder and installation path. Replace Folio.exe and install the signed Android APK over your existing app. Do not uninstall, clear app storage or import your existing notes again.

The Windows app keeps its library on the PC while your phone is away. Wait for Saved on PC before quitting. Android saves locally too. Open both copies on the same trusted network. Let them catch up automatically, or use Settings → Connect PC → Sync now. The PC now distinguishes a stored pairing from recent contact and confirmation of its current library revision. Private data uses a separate encrypted exchange. Files and reminders stay on the phone.

If reconnection fails, choose Pair phone on Windows and Pair again on Android. Choose the shared Wi-Fi or hotspot adapter and photograph the new code in Folio. If necessary, allow the current Folio.exe through Windows Firewall for your trusted private network. The phone uses TCP 37842 and optional discovery uses UDP 37842. Avoid guest networks that isolate clients. Never post the pairing link or QR.

First connection now keeps both sets of records when unrelated libraries reuse IDs. Identical records coalesce and conflicting copies can appear separately. For existing pairs the last common snapshot is used to reconcile offline changes. Check for a PC copy if you edited the same passage. Ordinary sync still has a 16 MiB limit.

Android version code 32. Windows x64 portable, unsigned.

## Previous release notes

# Folio Local 2.5.1

Folio keeps a copy on your PC and another on Android. You can edit on either device, including while separated. The two copies catch up when both are reachable. The local editor, QR generator, font and canvas are included in the executable. No hosting service, internet connection or account is used for sync.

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

## First connection

1. Export an Android backup in Settings. If a previous website has edits missing from the phone, use its Library settings → Export synced records before leaving it. Keep that JSON file safe.
2. Install the signed Android 2.5.1 APK over Folio. Do not uninstall your current app. The upgrade ignores the old online pairing. It does not erase the old hosted library.
3. Extract the Windows ZIP to a permanent folder on the PC. Run Folio.exe on Windows x64. This build has no Windows publisher signature. Your browser opens the local editor at http://127.0.0.1:37841/ on this PC. Look for the Folio icon near the Windows clock.
4. Join the same private Wi-Fi, or turn on your phone's hotspot and connect the PC to it. A Windows mobile hotspot also works on networks that allow connected devices to reach each other. Allow Folio through Windows Firewall on your trusted private network. Do not forward ports to the internet.
5. Choose Pair phone on the PC. If more than one address appears, choose the Wi-Fi or hotspot adapter connected to the phone. A code expires in five minutes and replaces an existing pairing only when redeemed.
6. Open Settings → Connect PC → Photograph QR code in Folio on Android. Take a clear photo, check the address and confirm. You can also paste the one-time link. Treat it as private. Wait for Up to date on the phone. Pairing an empty PC brings over the phone's library.

## Everyday use

Start Folio.exe when you want to connect. The phone reconnects automatically on the local network. The PC editor can be closed while Folio is running in the tray. Wait for Up to date before closing a page with edits. New versions are signalled to both editors as they are saved, so there is no need to refresh. Android background checks can be delayed by battery or network settings. Reopening Folio on Android triggers a check.

Folio combines independent changes to note text and canvas strokes. If two edits replace the same text, look for a second note marked PC copy or Other copy. Review other overlapping changes in Connect PC or in the PC prompt. The connection uses complete snapshots up to 16 MiB. Large drawings may take longer. Stacks, tags, notes, lists, tasks, drawings including embedded images, and tracker records sync. Attachments, recordings, reminders, device preferences and widget settings stay on Android.

## Backups and access

Library settings → Export synced records on the PC saves JSON without the pairing secret. Import a Folio export adds a full set of copies with fresh IDs. Only import if you need the additional copies. Importing an export already on your phone will duplicate those entries. Make separate phone backups to preserve phone-only data.

Your PC folder is %APPDATA%\Folio Local on Windows. The library.json file contains readable notes and private key material. Keep the folder private and use Windows account protection and disk encryption. Never share this file. Use a personal computer you trust. Other programs and users running on this machine can access its local editor. Use Library settings → Revoke phone access to invalidate a phone, then Disconnect on the phone. Both devices keep their local copies.

## If a connection stops

- Keep the PC awake and Folio.exe running. Check that the phone and PC are on the same private IPv4 network. Guest networks and isolation settings can prevent device-to-device connections. Try the phone hotspot instead. Check the date and time on both devices.
- On a trusted Windows network check the Private network profile and the firewall rule for Folio.exe. The browser uses loopback TCP 37841. The phone uses TLS on TCP 37842. Address discovery uses UDP 37842. Discovery is optional. A VPN can hide local devices.
- After switching networks, allow time for automatic discovery. If broadcasts are blocked and the address has changed, disconnect on the phone and pair with a new QR code from the same PC. If multiple networks appear, choose the correct adapter. Avoid public networks.
- To stop, wait for saves to finish and choose Quit Folio from the tray. The phone keeps local edits. Never uninstall to troubleshoot sync.

## Building from source

In the folio-local folder, use Go 1.23 or newer. The Windows build uses golang.org/x/sys/windows/registry pinned in go.mod. A network connection is needed for the first dependency download. Run the following commands on Windows x64 to test and build.

    go test ./...
    go build -trimpath -ldflags="-H=windowsgui -s -w" -o Folio.exe .

For Windows x64 from a Unix shell, prefix the build command with GOOS=windows GOARCH=amd64 CGO_ENABLED=0. Run with -no-browser to suppress the browser on startup, or -data followed by a separate directory to isolate a test library. The Android build instructions are in the sibling filo_space folder. Do not put private data inside public/ since this folder is embedded at compile time.

The local editor binds only to 127.0.0.1 and accepts API calls with an exact Host, a custom request header and same-origin checks. The LAN listener serves the paired sync API only. Android verifies the PC public key scanned in the QR code and the certificate IP. Discovery sends no notes or credentials. The PC stores the phone token digest. Revisions protect against concurrent writes and the event listener waits independently of saves. See api_test.go for the protocol checks.

The Windows icon object is included. To regenerate it from folio.ico run go run github.com/akavel/rsrc@v0.10.2 -ico folio.ico -o icon_windows_amd64.syso. For a non-Windows build use go build . without Windows linker flags.

See X-SYS-LICENSE.txt, DMSANS-OFL.txt, INTER-OFL.txt, GO-LICENSE.txt, GO-PATENTS.txt, QR-LICENSE.txt and RUBIK-OFL.txt in the Windows kit. The QR and Rubik notices are under public/ in the source.



### Visual resources

The launcher and desktop icons use the yellow grid, paper and checkmark from 2.4.1. The in-app controls keep their classic glyphs. The newer Entertainment cover is retained. The local file named unicons.js now contains the classic SVG paths and supplemental controls. Android and Windows share the canvas tests and the Private authentication and editing code. Run the Python tests under folio-local/tests with Playwright and Chromium installed. Set CHROMIUM to your Chromium executable if needed.
