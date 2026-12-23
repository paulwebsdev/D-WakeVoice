# WakeVoice — Development Plan

## Batch 1 — Foundation
- [x] Product direction, repository structure and Android Compose scaffold.
- [x] Baseline Android CI build and unit tests passed.
- [ ] Physical-device smoke test.

## Batch 2 — Android UI and alarm management
- [x] Home dashboard, clock/date, alarm list and create flow.
- [x] Local alarm model and SharedPreferences/JSON persistence.
- [x] Create, edit name/time/message, delete and enable/disable alarms.
- [x] Weekly repeat-day settings, categories and message variants.

## Batch 3 — Voice studio
- [x] Android TextToSpeech test-voice action.
- [x] Installed voice selection and preview.
- [x] Saved speech-speed preferences and speaking-style presets.
- [x] Optional on-device voice recording for an alarm.
- [x] Preview and playback of a personal recording; recording stays in app-private storage.
- [ ] Complete voice-engine and recorder lifecycle verification on devices.

## Batch 4 — Ringtones and snooze
- [x] Device alarm sound toggle.
- [x] Per-alarm system ringtone picker.
- [x] Configurable snooze from 1–30 minutes.
- [x] Snooze and dismiss from the ringing screen and notification.

## Batch 5 — Alarm reliability
- [x] AlarmManager scheduling and exact-alarm fallback.
- [x] Repeating alarm rescheduling.
- [x] Restore after reboot, clock/timezone changes, app update and exact-alarm permission changes.
- [x] Foreground alarm playback service and bounded wake lock.
- [x] High-priority notification with snooze/dismiss actions.
- [x] Full-screen ringing activity and lock-screen display flags.
- [x] Notification permission request and exact-alarm settings onboarding.
- [ ] Validate behavior on physical devices, Doze and OEM battery restrictions.
- [ ] Confirm Android 14+ full-screen intent access and notification settings.

## Batch 6 — Web companion
- [x] Responsive web dashboard and alarm CRUD.
- [x] Browser speech voice preview and local browser storage.
- [x] Render static-site deployment.
- [ ] Optional PWA enhancements; browser alarms remain best-effort only.

## Batch 7 — Verification and release
- [x] Initial unit tests for time formatting, repeat detection and message variants.
- [x] Tests for recording references and custom snooze values.
- [ ] Run CI against the latest personal-recording implementation and confirm APK artifact.
- [ ] Physical-device testing, accessibility and performance review.
- [ ] App icon, onboarding, privacy disclosures, signing and distribution.

## Batch 8 — Optional accounts and sync
- [ ] Consider cloud sync only after the offline Android experience is reliable.

> Important: WakeVoice is an early prototype. A previous Android CI build passed tests and APK assembly, but the newest personal-recording and alarm-recovery changes still require a fresh successful CI run and physical-device testing. Alarm reliability varies by Android version and manufacturer. Do not rely on this prototype for critical alarms until those tests pass. The web companion stores data in browser localStorage and cannot guarantee alarms while the browser is closed.
