# WakeVoice — Unified Release Goal

## Goal
Deliver WakeVoice as a polished, dependable Android-first voice alarm app, with the web companion as a secondary management and preview experience. All remaining work belongs to this one release goal; batches are implementation checkpoints, not separate product goals.

## Product rules
- Android is the authoritative alarm experience and must work offline.
- Never promise that a browser alarm will fire while its browser is closed.
- A normal Android app cannot power on a fully powered-off phone; scheduled power-on is firmware-controlled and remains out of scope.
- Keep personal voice recordings on-device unless the user explicitly enables a future sync feature.
- Do not treat the prototype as dependable for critical alarms until real-device tests pass.

## Existing implementation
- [x] Multiple alarms, create/edit/delete, enable/disable and weekly repeat days.
- [x] Custom labels, spoken messages, random message variants and categories.
- [x] Installed Android TTS voice selection, preview and speed preference.
- [x] Speaking-style presets and optional personal voice recording.
- [x] Per-alarm ringtone, sound toggle and configurable 1–30 minute snooze.
- [x] Snooze/dismiss controls, full-screen ringing activity and ongoing notification.
- [x] Alarm restore after reboot, time/timezone changes, app update and exact-alarm permission changes.
- [x] Local-first Android persistence and responsive web companion.
- [x] Android CI workflow that runs unit tests, assembles a debug APK and uploads it as an artifact.

## Remaining work — one release goal

### A. Build health and correctness
- [x] Run Android CI: unit tests and debug APK assembly passed for commit `7dc96f30`; rerun required for the newer vibration-pattern commits.
- [ ] Review alarm scheduling, repeating alarms, snooze, notification actions and playback resource cleanup.
- [ ] Verify microphone permission, recording cancellation, preview, replacement and deletion paths.
- [x] Add regression tests for next-alarm calculations (one-time and weekly repeat); broader scheduling and persistence regression coverage remains.
- [ ] Produce a fresh debug APK artifact only after CI succeeds.

### B. Complete alarm experience
- [x] Add configurable gradual volume ramp with safe defaults; validate on physical devices.
- [x] Add per-alarm vibration on/off control with repeating vibration while ringing.
- [x] Add selectable vibration patterns (Standard, Pulse and Heartbeat).
- [x] Add optional gradual volume ramp over approximately 30 seconds (per alarm; disabled by default).
- [x] Add optional flashlight alert with runtime camera permission, flash capability checks, opt-in and automatic shutdown on stop/snooze. Physical-device validation remains outstanding.
- [x] Improve ringing screen hierarchy, high-contrast text and large touch targets; add adjustable snooze duration (1–30 minutes) directly on the ringing screen.
- [x] Improve snooze controls and make active alarm state clear, including per-ring minute adjustment and clear ringing status.
- [ ] Keep every enhancement optional and avoid changing existing alarms unexpectedly.

### C. Voice Studio
- [x] Add a local recording library with preview and safe deletion of unassigned recordings; alarm editing supports replacing or clearing an attached recording. Renaming remains.
- [ ] Make voice and speech preferences easier to understand.
- [x] Support per-alarm personal recording assignment with TTS fallback.
- [ ] Verify that recording playback and TTS fallback never overlap.

### D. Smart features
- [x] Add an on-demand spoken motivation feature; scheduled daily delivery remains to be implemented.
- [ ] Add optional spoken weather only when the user grants location permission or chooses a location; provide a clear offline fallback.
- [x] Add a live next-alarm summary and countdown to the Android dashboard.
- [ ] Add voice-command alarm creation only with explicit confirmation before saving or changing an alarm.
- [ ] Do not make network features a dependency for alarms.

### E. Design and web companion
- [x] Add persistent light/dark theme switching and improve the Android dashboard with a live next-alarm summary. Further editor/onboarding/empty-state polish remains.
- [ ] Add consistent WakeVoice icon/branding and light/dark theme support.
- [x] Add PWA manifest, app icon, service-worker caching and conditional install prompt for the web companion shell.
- [x] Improve web companion next-up calculation and visibly explain browser alarm limitations. Installability checks on target browsers remain.
- [ ] Clearly label browser alarms as best-effort and keep Android as the reliable alarm surface.

### F. Privacy, device testing and release
- [x] Add a plain-language prototype privacy notice describing local alarm data and on-device voice recordings.
- [ ] Test on a physical Android phone: locked screen, Doze/battery saver, reboot, time change, repeating alarms, snooze, dismiss, microphone and ringtone.
- [ ] Check Android 13+ notification permission and Android 14+ full-screen intent behavior.
- [x] Add Android launcher icon.
- [x] Add a prototype privacy notice covering on-device alarms, recordings and browser storage.
- [ ] Add release signing instructions and versioning.
- [ ] Prepare Play Store listing assets and release checklist.
- [ ] Keep cloud sync optional and defer it until local reliability is proven.


### Additional implementation batch — December 23, 2026
- [x] Add an in-app device-readiness panel for notification permission, exact-alarm access and battery-optimization status, with shortcuts to Android settings.
- [x] Add safe local voice-recording renaming; update alarm references when an assigned recording is renamed.
- [x] Add environment-variable-based release signing configuration. Signing secrets and keystore files are not stored in the repository.
- [ ] Verify the new readiness panel and recording rename flow on Android devices.
- [ ] Verify Gradle release configuration with a locally generated test keystore; never place signing credentials in source control.
- [ ] Add spoken weather with explicit location consent or manual location selection.
- [ ] Add voice-command alarm creation with confirmation before saving.
- [x] Add a scheduled daily motivational alarm shortcut that creates a repeating seven-day alarm with varied spoken encouragement.
- [ ] Add further onboarding and editor/settings polish.
- [ ] Finish web installability checks and final privacy/store listing material.

## Definition of done
WakeVoice is ready for a public beta only when:
1. Latest CI passes unit tests and APK assembly.
2. A fresh APK is available and installs on the target phone.
3. Core alarm flows pass physical-device testing, including locked-screen delivery, repeat, snooze, dismiss and reboot restoration.
4. Permissions and battery restrictions are explained clearly.
5. Privacy disclosures and release branding are present.

## Current verification status
The latest Android CI run is **#192**, for commit `9dad19384a22b93a3db3f13313060e9f6d29025e`, and it **passed**. Its Android job completed unit tests, debug APK assembly and artifact upload successfully. A fresh `wakevoice-debug-apk` artifact is available (about 9.3 MB; artifact expires March 23, 2027). The matching Render web companion deployment is **live**. This verifies the CI build only; physical-device testing and signed-release preparation remain outstanding.

Android CI run #114 passed for commit `04f1bb1`, including unit tests, debug APK assembly and artifact upload for flashlight alerts and enhanced ringing-screen controls. Additional dashboard, theme, next-alarm calculation, regression-test and web-companion changes have since been committed; their latest CI run must pass before they are considered verified. Physical-device testing has not been confirmed. Do not describe the current prototype as release-ready until the definition of done is met.


## Recent implementation batch (December 23, 2026)
- [x] Persistent Android light/dark theme toggle.
- [x] Android live clock and next-alarm countdown.
- [x] On-demand spoken motivational messages (not an automatically scheduled daily announcement).
- [x] Regression tests for one-time and weekly next-alarm calculations.
- [x] Web companion now calculates the actual next occurrence instead of simply choosing the earliest clock time.
- [x] Web companion displays a clear best-effort browser alarm notice.
- [ ] Await CI for the newest commits and inspect any failures.
- [ ] Verify Render's automatic deployment of the latest web changes.

- [x] Add Voice Studio recording-library listing, preview, refresh and safe deletion rules (assigned recordings cannot be deleted from the library).


## Latest implementation batch — December 23, 2026
- [x] Add an optional wake-up maths challenge setting to Device Readiness; when enabled, the ringing screen requires a correct addition answer before dismissing.
- [x] Hide the notification's direct dismiss action while the challenge is enabled; snooze remains available.
- [ ] Verify challenge behaviour on device, including lock screen and notification shade.
- [ ] Run CI for the voice-command and maths-challenge commits; inspect and fix any failures.
- [ ] Continue remaining reminder/routine, spoken weather, scheduled briefing, onboarding and web companion work.

- [x] Add a user-configurable daily motivational alarm shortcut; it asks for a time and schedules a repeating alarm with rotating messages.


## Smart assistant additions — December 23, 2026
- [x] Add optional manual-city spoken weather briefings using Open-Meteo geocoding and current conditions. The feature runs only on user request and requires internet; no location permission is requested and alarms remain offline.
- [x] Add optional wake-up maths challenge; when enabled, users must answer a simple addition question on the ringing screen to dismiss. Notification shade direct-dismiss is hidden while enabled; snooze remains available.
- [x] Add scheduled daily motivation shortcut: choose a time and create a repeating seven-day alarm with rotating motivational messages.
- [x] Wrap the dashboard's alarm actions for narrow mobile screens.
- [ ] CI verification and physical-device testing for these additions remain required.


## Personal reminders — implementation update
- [x] Add a reminder shortcut in the Android dashboard.
- [x] Let the user enter a reminder title and choose a time.
- [x] Save reminders as one-time spoken alarms using the existing local AlarmStore and AlarmScheduler.
- [x] Clarify that the reminder schedules for the next occurrence of the selected clock time; date-specific scheduling is not implemented yet.
- [ ] Verify on-device delivery, edit/delete behaviour and reboot restoration.


## Personal productivity and history — December 23, 2026
- [x] Add a personal reminder shortcut using the existing one-time AlarmManager schedule.
- [x] Add local alarm history for triggered, snoozed and dismissed events, capped at 100 records.
- [x] Add an alarm history viewer and clear-history action.
- [x] Add Voice Studio pitch control (0.5×–2.0×) alongside voice selection and speaking rate.
- [x] Add Morning, Study and Workout smart routine templates. Each creates three daily repeating spoken alarms spaced 30 minutes apart.
- [x] Update the web privacy notice for manual-city weather requests and locally stored alarm history.
- [ ] Verify new flows on an Android device, including routine editing and history event accuracy.
- [ ] CI must pass on the latest commit before release artifacts are treated as verified.


## Backup and first-run experience — December 23, 2026
- [x] Add validated JSON export of saved alarm settings through Android's document picker.
- [x] Add JSON backup restore with basic structure and time validation; existing scheduled alarms are cancelled and restored enabled alarms are rescheduled.
- [x] Add first-run onboarding with feature overview and Android alarm reliability guidance.
- [x] Update privacy documentation for user-controlled local backup export and restore.
- [ ] Test import/export on the itel A06 and verify backups across app upgrades.
- [ ] Review malformed and oversized backup handling before public release.


## Web companion backup tools — December 23, 2026
- [x] Add browser-side JSON export for web companion alarms.
- [x] Add validated JSON import with file-size and record-count limits and user confirmation before replacing browser alarms.
- [x] Keep web backup files on the user's device; no backup upload endpoint is used.
- [ ] Verify PWA installation and backup import/export in Android Chrome and desktop browsers.


## Date-specific reminders — December 23, 2026
- [x] Add an optional exact scheduled timestamp to alarm records with backward-compatible storage.
- [x] Add calendar date and time pickers for one-time personal reminders.
- [x] Schedule date-specific reminders at their selected timestamp and automatically disable them after they fire.
- [x] Display the selected date and time on the alarm card and preserve the date when editing the reminder.
- [ ] Test date-specific reminder delivery, reboot restoration, time-zone changes and past-date handling on physical devices.


## Portable alarm backups
- [x] Android import accepts both native Android alarm JSON arrays and the web companion backup envelope.
- [x] Web companion import accepts its own backup format and Android alarm JSON exports, translating repeat-day numbering.
- [x] Android import limits file size and record count and validates times, unique IDs and web repeat-day values.
- [ ] Verify cross-platform import/export with representative backups from both clients.


## Reminder calculation regression tests
- [x] Route both dashboard countdown and next-alarm selection through one shared next-occurrence helper.
- [x] Add unit tests for future exact-date reminders and expired one-time reminder timestamps.


## Latest release-gate update — December 23, 2026
- [x] Android CI run #192 passed unit tests and `:app:assembleDebug` for the latest commit; debug APK artifact uploaded.
- [x] Render deployment for the same latest commit is live.
- [x] Add optional voice-command alarm creation with confirmation, wake-up maths challenge, manual-city spoken weather, scheduled motivation, smart routines, exact-date reminders, alarm history, pitch controls, backup/restore and local-data clearing.
- [x] Add cross-platform Android/web alarm backup import and export.
- [x] Add release-signing configuration and a manually triggered signed-APK workflow; it requires four repository Actions secrets before it can run.
- [ ] Review alarm scheduling, repeat, snooze, notification actions and playback resource cleanup beyond the existing unit-test coverage.
- [ ] Complete physical-device tests on the itel A06 and a newer Android device, including locked screen, Doze, reboot, permissions, recording, vibration and flashlight.
- [ ] Generate and securely configure the signing keystore/secrets, then produce and test a signed release build.
- [ ] Complete Play Store listing assets, privacy contact, Data safety declarations and internal testing.

A passing debug CI build is not a public-release approval. Do not mark WakeVoice release-ready until the physical-device matrix and signed-release gates are complete.
