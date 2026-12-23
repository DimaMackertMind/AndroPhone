# CLAUDE.md – AndroPhone

Custom Android dialer (package `de.mackerts.telefon`) that replaces the stock phone app.
Kotlin + Jetpack Compose, single `app` module, no third-party UI libraries. minSdk 31, targetSdk 36.

## Conventions

- **Repo language is English**: README, commit messages, release notes, code comments.
- **App UI language is German** (all user-facing strings are inline German text).
- Design: call screen looks like iOS; the rest is modern frosted/milky glass, monochrome, rounded,
  compact (iOS-26-style grouped rows, small glass buttons). No loud green/blue accents outside the call buttons.
- Must work on any phone (Android 12+): never hardcode device-, account-, SIM- or contact-specific values.
- Never remove existing UI elements silently; say upfront if a design idea doesn't fit.

## Build & install

```bash
./gradlew -q assembleRelease
adb install -r app/build/outputs/apk/release/app-release.apk
adb shell cmd package compile -m speed-profile -f de.mackerts.telefon
adb shell cmd role get-role-holders android.app.role.DIALER   # must print de.mackerts.telefon
```

- Release signing uses `keystore.properties` + `telefon-release.jks` in the project root. **Never commit them,
  never regenerate them**: updates only install over an existing copy when signed with the same key.
- Release builds are R8-minified; to confirm a new build is installed, grep the dex for a new string.

## Releases

1. Bump `versionCode` and `versionName` in `app/build.gradle.kts`
2. Build, then `git tag -a vX.Y -m "AndroPhone X.Y"` and push the tag
3. `gh release create vX.Y AndroPhone-X.Y.apk --title "AndroPhone X.Y" --notes …` (English notes)

## Testing on a real device – SAFETY RULES

The app is the real default dialer on a real phone. A blind tap once placed a real call.

- **Never `adb install` while the user may be calling.** Updating the package kills the InCallService; a call
  that is running or being placed at that moment falls back to the stock Google dialer UI. Right before installing, check that
  `adb shell dumpsys telecom | sed -n '/mCalls:/,/mCallAudioManager/p' | grep -c "TC@"` prints 0, and tell the user an install is coming.
- Take a screenshot (`adb exec-out screencap -p > file.png`) **before every tap** and look at it.
- One tap per step. Never chain blind taps.
- Never tap call buttons, favourite cards (tap = call), or swipe right on rows (= call).
- In the call history a tap opens the info sheet (no call), but only in current builds; verify the build first.
- After testing: the same check must print 0 (a plain `grep -A1 "mCalls:"` falsely matches `mCallAudioManager`).
- Never save/delete real contacts while testing (the contact editor writes to the user's Google account).

## Screenshots (anonymous)

Use demo mode only, never real data:

```bash
adb shell am force-stop de.mackerts.telefon
adb shell am start -n de.mackerts.telefon/.MainActivity --ez demo true
```

Made-up contacts/calls with numbers from the film/TV range 030 23125 xxx and abstract pictures (`Demo.kt`).
In-memory only; force-stop and start normally afterwards. Optionally use the SystemUI demo mode for a clean status bar.

## Architecture (`app/src/main/java/de/mackerts/telefon/`)

| File | Purpose |
|---|---|
| `MainActivity.kt` | Entry point, dialer role request, permissions, demo flag |
| `CallService.kt` / `CallManager.kt` | `InCallService`, call state (`CallInfo`, Wi-Fi flag, etc.) |
| `CallActivity.kt`, `ui/CallScreen.kt` | Incoming/ongoing call UI (iOS style, caller video/photo) |
| `Contacts.kt` | `ContactRepo` (contacts, numbers, recents, photo cache), `Dialer`, T9 `DialSearch` |
| `ContactEditor.kt`, `ui/ContactEditScreen.kt` | Own contact editor; writes to the Google raw contact, change-only, KEEP_TOGETHER aggregation |
| `CallerPhotos.kt`, `CallerVideos.kt`, `ui/PhotoEditor.kt` | Full-res caller photo / caller video per contact (keyed by lookupKey) |
| `ui/PhoneApp.kt` | Tabs: favourites, history, contacts, keypad; contact detail page |
| `ui/CallInfoSheet.kt` | Bottom sheet when tapping a history row |
| `ui/Settings.kt` | Settings, ringtone row, backup card, overlay permission |
| `Features.kt` | Call notes, quick replies, speed dial, settings prefs, call history helpers |
| `Blocking.kt`, `SpamScreeningService` | Block list, call screening |
| `Backup.kt` | ZIP export/import of what Google doesn't sync |
| `SpecialCodes.kt` | `*#06#`, `*#*#…#*#*` handling on the keypad |
| `FavoritesWidget.kt`, `MissedCalls.kt` | Home-screen widget, missed-call notifications |
| `Demo.kt` | Demo data for screenshots |

## Known platform limits

- IMEI can't be read by non-system apps (shows a hint and opens device info instead).
- The full-screen call UI needs "display over other apps" (SYSTEM_ALERT_WINDOW) to appear while another app is in the foreground.
- Spam protection / quiet hours need the CALL_SCREENING role (switch in the app's spam settings).
