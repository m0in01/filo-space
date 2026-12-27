![Folio — Free and open-source notes, lists and sketches for Android and Windows](docs/images/folio.png)

# Folio

Write a shopping list on your laptop, check off items from your phone’s home screen, and sketch the route home. **Folio works offline.** When your devices share Wi-Fi or a hotspot, they can sync directly for free. No account or cloud subscription is required.

**Android 8+ · Windows 10/11 x64 · [MIT license](LICENSE)**

[Get started](#get-started) · [Pair your devices](#pair-your-devices) · [Private vault](#private-vault) · [Build from source](#build-from-source)

## Get started

Open **Releases** on this repository and choose the APK for Android or the Windows x64 ZIP. Back up your notes before updating. Install the APK over your existing copy. On Windows, extract the ZIP, launch **Folio.exe**, and leave it running in the system tray. The editor opens in your browser at `http://127.0.0.1:37841/` on your PC. The Windows executable is unsigned.

## Stacks and tags

![Stack rows with segmented color rings and a filtered list of pastel note cards](docs/images/stacks.png)

Give a project its own stack. Each distinct tag color gets a segment of its ring. Tap **+** beside a stack to add an entry, or open it and tap a tag to narrow the list. **All** brings everything back.

## Private vault

![Private journal with Personal and Travel tags](docs/images/private.png)

Private keeps encrypted notes, drawings, stacks and tags out of public search, widgets and ordinary exports. It locks when hidden or after three minutes of inactivity. Supported Android devices offer biometric unlock.

**Pair first if you plan to sync Private.** Create one long passphrase on one device, wait for sync, then unlock on the other. Independently created vaults cannot merge. There is no passphrase reset. Ordinary notes remain readable on your PC. [Read about security and backups](folio-local/README.md#private).

## Infinite canvas

![A Sunday cycling route drawn on Folio’s dotted canvas with landmarks and text](docs/images/canvas.png)

Pan beyond the screen, zoom in for detail, and mix handwriting, text, shapes and images. Lock a sketch while you annotate it. Drag the adjustable eraser across a line to cut just the part you touch.

## Home screen widgets

![Four Android widgets for tasks, activity, reading progress and notes](docs/images/widgets.png)

Link a widget to an existing checklist, note, stack or tracker. Check off tasks, edit a note or log progress without opening the full Android app. Choose **Keep Forever** or **Refresh Every Day** for Today. Saved checklists keep their tasks in either mode.

## Customization

![Android settings and the Windows Appearance panel showing independent background and accent colors](docs/images/customize.png)

Choose independent background and accent colors, fonts and motion speed. Adjust widget opacity on your home screen. On Windows, set a global keyboard shortcut to bring Folio forward.

## Pair your devices

![Folio’s Windows editor with a garden stack and tagged notes](docs/images/sync.png)

1. **Connect** both devices to the same trusted Wi-Fi network, or connect your laptop to your phone’s hotspot.
2. **On Windows**, run Folio and choose **Pair phone**. Allow access on private networks if Windows asks.
3. **On Android**, open **Settings → Connect PC → Photograph QR code**. Scan the code, verify the address, and confirm. Wait for **Up to date**.

Keep Folio running on the PC. Edit offline on either device and let them catch up when they reconnect. Keep pairing codes private.

Notes, lists, stacks, tags, drawings and tracker records sync. Standalone attachments, recordings, reminders and device settings stay local. Regular and Private snapshots each have a 16 MiB limit. Android battery restrictions can delay updates. [Troubleshoot sync](folio-local/README.md#if-a-connection-stops).

## Build from source

- [Android](filo_space/README.md) uses Kotlin, Jetpack Compose and Room. With JDK 17 or 21 and SDK 35 installed, run `./gradlew testDebugUnitTest assembleDebug` inside `filo_space`.
- [Windows](folio-local/README.md#building-from-source) uses Go and a bundled browser editor. With Go 1.23+ on Windows x64, run `go test ./...` and `go build -trimpath -ldflags="-H=windowsgui -s -w" -o Folio.exe .` inside `folio-local`.

## Contributing

Issues and pull requests are welcome. Include the platform, Folio version, steps to reproduce and expected behavior. Use sample notes in screenshots. Never attach library files, passphrases, private notes or pairing codes.

## License

Folio’s original code is available under the [MIT License](LICENSE). Third-party components retain their own terms. See [third-party notices](THIRD_PARTY.md).
