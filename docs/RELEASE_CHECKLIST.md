# WakeVoice Release Checklist

This document is the release gate for the Android app and its web companion. A successful debug build is not a public-release approval.

## Current app identity

- Application ID: `com.paulwebsdev.wakevoice`
- Current version: `0.1.0` (`versionCode 1`)
- Minimum Android version: API 26 (Android 8.0)
- Target SDK: 35
- Primary release surface: Android APK / Android App Bundle
- Web companion: https://wakevoice-web.onrender.com

## Before creating a release build

- [x] Confirm the latest GitHub Actions Android workflow passes unit tests and assembles the APK (run #192, latest commit `9dad19384a22b93a3db3f13313060e9f6d29025e`).
- [ ] Install the generated build on the target itel A06 and at least one newer Android device.
- [ ] Test alarms with the screen on, screen locked, app backgrounded and app removed from Recents.
- [ ] Test exact-alarm permission granted and denied.
- [ ] Test notification permission granted and denied on Android 13+.
- [ ] Test Android 14+ full-screen alarm access granted and denied; verify the Device Readiness Centre links to the correct system setting.
- [ ] Test reboot restoration, time changes, timezone changes and app updates.
- [ ] Test one-time alarms, every repeat-day combination, snooze, dismiss and multiple alarms.
- [ ] Test sound off/on, custom ringtone, TTS, personal recording, recording deletion and TTS fallback.
- [ ] Test vibration patterns, gradual volume and flashlight with permission granted/denied and flash unavailable.
- [ ] Test battery saver / Doze and document manufacturer-specific restrictions.
- [ ] Confirm that alarms remain local and that voice recordings are never uploaded.
- [ ] Review privacy disclosures and permission explanations.

## Signing and versioning

1. Create an upload keystore locally using Android Studio or the JDK `keytool` command.
2. Store the keystore and its passwords in a secure password manager or protected CI secrets.
3. Never commit a keystore, signing password, key password or private signing material to GitHub.
4. Add a release signing configuration that reads secrets from environment variables or CI secrets; do not hard-code credentials in Gradle files.
5. Increment `versionCode` for every Play Store upload and update `versionName` for user-visible releases.
6. Build and test a signed Android App Bundle (`.aab`) for Google Play. Keep a separately signed APK only where direct distribution is intended.
7. Keep a secure backup of the upload keystore and document who can access it.

## Google Play listing preparation

- [ ] Final app name and short description.
- [ ] Full description that accurately explains offline-first alarms and device limitations.
- [ ] High-resolution app icon (512 × 512).
- [ ] Phone screenshots showing dashboard, alarm editor, Voice Studio and ringing screen.
- [ ] Feature graphic (1024 × 500).
- [ ] Public privacy policy URL and a working privacy contact address.
- [ ] Accurate Data safety form and permission declarations.
- [ ] Content rating questionnaire.
- [ ] App access instructions if any features require special setup.
- [ ] Internal testing track release and tester feedback.
- [ ] Production rollout only after test results and policy review.

## Physical device test record

Record device model, Android version, date, test conditions, expected result, actual result and any issue. Do not mark a test complete based only on emulator or CI results.

| Test | Status |
| --- | --- |
| itel A06 alarm while screen locked | Not tested |
| itel A06 alarm after app is swiped away | Not tested |
| itel A06 reboot restoration | Not tested |
| itel A06 Doze / battery saver | Not tested |
| itel A06 snooze and dismiss | Not tested |
| itel A06 personal recording playback | Not tested |
| itel A06 vibration and flashlight | Not tested |
| Newer Android device regression | Not tested |

## Known limitations to disclose

- An ordinary Android app cannot power on a completely powered-off phone. Any scheduled power-on behavior is controlled by device firmware.
- Android manufacturers may apply battery restrictions that affect background execution; users may need to allow WakeVoice to run without battery optimization.
- The web companion is a best-effort companion. Browsers may suspend timers or stop alarms when closed; it is not a replacement for the Android alarm app.
- Weather and other network-based smart features must never be required for an alarm to ring.

## Release decision

Do not call WakeVoice release-ready until CI passes for the exact release commit, a signed release build is produced, the physical-device matrix is completed, privacy and store declarations are accurate, and the release candidate has been reviewed.


## December 23 feature review
- [x] First-run onboarding and device reliability guidance implemented.
- [x] Date-specific one-time reminders implemented using exact timestamps.
- [x] Smart routine templates implemented (Morning, Study, Workout; three repeating alarms each).
- [x] Alarm history viewer and local event storage implemented (100 most recent events).
- [x] Voice Studio supports voice selection, rate, pitch, recording preview and recording library management.
- [x] Android alarm settings can be exported/imported as a local JSON backup.
- [x] Web companion supports local JSON backup import/export and alarm deletion.
- [ ] Verify all new functionality on a physical itel A06.
- [ ] Verify date-specific reminders across reboot, clock/time-zone changes, daylight-saving changes where applicable, and manufacturer battery management.
- [ ] Verify web PWA import/export in supported mobile and desktop browsers.
- [ ] Review release privacy wording and contact details before public launch.


## Signed release automation
The manually triggered workflow `.github/workflows/android-release.yml` builds and uploads both a signed release APK for direct testing and a signed Android App Bundle (`.aab`) for Play Console. Before running it, add these repository Actions secrets:
- `WAKEVOICE_KEYSTORE_BASE64`: base64-encoded JKS/keystore file.
- `WAKEVOICE_KEYSTORE_PASSWORD`: keystore password.
- `WAKEVOICE_KEY_ALIAS`: signing key alias.
- `WAKEVOICE_KEY_PASSWORD`: signing key password.

Keep a secure offline copy of the keystore and passwords. Losing the signing key can prevent future updates from being accepted under the same app identity. Do not commit the keystore or passwords.


## Local data controls
- [x] Add a Clear local data action for Android alarms, app-private voice recordings, alarm history and preferences.
- [x] Warn users to export an alarm backup before clearing local data.
- [ ] Verify deletion removes all voice-note files and cancels all pending alarm PendingIntents on device.


## Latest CI and deployment evidence — December 23, 2026
- Android workflow run: #192 — **success**.
- Verified steps: unit tests, debug APK assembly and artifact upload all succeeded.
- Debug artifact: `wakevoice-debug-apk` (about 9.3 MB; expires March 23, 2027).
- Render web companion: latest commit deployment is **live**.
- This is a successful debug build, not a signed release candidate. Device testing, signing secrets, signed release validation and store preparation remain open release gates.

- [x] Update signed release automation to build both APK and AAB artifacts after the signing secrets are supplied.

- [x] Add Android 14+ full-screen alarm access status and a direct settings shortcut to Device Readiness.
