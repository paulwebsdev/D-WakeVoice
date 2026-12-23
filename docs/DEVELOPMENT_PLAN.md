# WakeVoice — Development Plan

## Batch 1 — Foundation
- [x] Product direction, repository structure and Android Compose scaffold.
- [ ] Build verification and device smoke test.

## Batch 2 — Android UI foundation
- [x] Home dashboard, clock/date, alarm list and create flow.
- [x] Alarm status and delete/toggle controls.

## Batch 3 — Alarm data and management
- [x] Local alarm model and persistence.
- [x] Create/delete/toggle and one-shot scheduling.
- [x] Weekly repeat-day settings and stored alarm categories.

## Batch 4 — Speech engine
- [x] Android TextToSpeech and test-voice action.
- [x] Message variants and simple spoken-style prefixes.
- [x] Speech rate/pitch engine support.
- [x] UI voice selection, installed voice preview and saved speech-speed preferences.
- [ ] Complete engine lifecycle verification.

## Batch 5 — Ringtones and recordings
- [x] Optional device default alarm sound.
- [ ] User-selectable ringtones and audio preview.
- [ ] Personal voice recording and playback.

## Batch 6 — Alarm reliability
- [x] AlarmManager scheduling and exact-alarm fallback.
- [x] Repeating alarm rescheduling and boot/time restore.
- [x] Foreground alarm playback service.
- [x] High-priority alarm notification with snooze/dismiss actions.
- [x] Full-screen ringing activity and lock-screen display flags.
- [x] Notification permission request and exact-alarm settings onboarding.
- [ ] Validate behavior on physical devices, Doze, locked screen and OEM battery restrictions.
- [ ] Confirm Android 14+ full-screen intent access and notification settings.

## Batch 7 — Advanced reminders
- [x] Random message variants, categories and basic speaking-style presets.
- [x] Five-minute snooze action.
- [ ] Edit saved alarms, configurable snooze duration and routine builder.

## Batch 8 — Testing and accessibility
- [x] Initial unit tests for alarm formatting, repeat detection and message variants.
- [ ] Confirm GitHub Actions build and unit tests pass.
- [ ] Physical-device testing, accessibility and performance review.

## Batch 9 — Web companion
- [x] Responsive web dashboard and alarm CRUD.
- [x] Browser speech voice preview and local browser storage.
- [x] Render static-site deployment.
- [ ] Optional PWA enhancements; browser alarms remain best-effort only.

## Batch 10 — Optional accounts and sync
- [ ] Consider cloud sync only after the offline Android experience is reliable.

## Batch 11 — Release preparation
- [ ] App icon, onboarding, privacy disclosures, signing and distribution.

> Important: WakeVoice is still an early prototype. The Android changes are committed but have not yet been verified by a successful CI build or physical-device test. Alarm reliability varies by Android version and device manufacturer. Do not rely on this prototype for critical alarms until those tests pass. The web companion stores data in browser localStorage and cannot guarantee alarms while the browser is closed.
