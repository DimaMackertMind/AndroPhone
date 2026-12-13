# AndroPhone

A modern phone (dialer) app for Android with an iOS-inspired, frosted-glass design.
It replaces the stock phone app: calls, call history, contacts, favourites and keypad.

> The app UI is currently in German.

<p>
  <img src="screenshots/favorites.png" width="260" alt="Favourites">
  <img src="screenshots/recents.png" width="260" alt="Call history">
  <img src="screenshots/callinfo.png" width="260" alt="Call info">
</p>
<p>
  <img src="screenshots/contacts.png" width="260" alt="Contacts">
  <img src="screenshots/contact.png" width="260" alt="Contact page">
  <img src="screenshots/keypad.png" width="260" alt="Keypad with T9 search">
</p>

*Screenshots use demo data: made-up names, numbers from the range reserved for film/TV, abstract pictures.*

## Features

- **Call screen** with a caller video or a full-resolution caller photo per contact
- **Call history** grouped by day; tap shows call details, swipe right to call, swipe left to message, Wi-Fi calls are marked
- **Contacts** with a built-in editor that syncs with Google Contacts (create, edit, delete)
- **Favourites** as photo cards with frosted-glass name bands, plus "frequently called"
- **Keypad** with T9 name search, speed dial and special codes (`*#06#`, `*#*#…#*#*`)
- **Spam protection**, quiet hours, per-contact ringtone, call notes, quick replies
- **Backup & restore** of what Google doesn't sync (caller videos/photos, settings)
- Favourites home-screen widget, light and dark theme

## Requirements

- Android 12 (API 31) or newer
- The app must be set as the default phone app

## Install

1. Download `AndroPhone-x.y.apk` from [Releases](../../releases)
2. Open it on the phone and allow installing from unknown sources
3. Start the app and confirm it as the default phone app
4. Settings → Calls → enable "always show call screen" (display over other apps)

## Build

```bash
./gradlew assembleRelease
```

Release builds are signed with a private key that is **not** part of this repository.
Create a `keystore.properties` in the project root:

```properties
storeFile=../telefon-release.jks
storePassword=…
keyAlias=…
keyPassword=…
```

### Demo mode (for screenshots)

```bash
adb shell am force-stop de.mackerts.telefon
adb shell am start -n de.mackerts.telefon/.MainActivity --ez demo true
```

Shows made-up contacts and calls only; real data is never touched. It ends when the app is restarted normally.
