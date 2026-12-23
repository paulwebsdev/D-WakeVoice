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
- [x] Speech rate/pitch controls in the engine.
- [ ] UI voice selection, preview, and complete engine lifecycle verification.

## Batch 5 — Ringtones and recordings
- [x] Optional use of the device's default alarm sound.
- [ ] User-selectable ringtones and audio preview.
- [ ] Personal voice recording and playback.

## Batch 6 — Android alarm reliability
- [x] AlarmManager scheduling, receiver and exact-alarm fallback.
- [x] Repeating alarm rescheduling.
- [x] Restore scheduled alarms after reboot and time/time-zone changes.
- [ ] Notification/full-screen alarm UI, foreground audio playback, snooze/dismiss, permission onboarding and OEM battery testing.
- [ ] Verify delivery while locked, in Doze and after process termination.

## Batch 7 — Advanced reminders
- [x] Random message variants.
- [x] Categories and basic speaking-style presets.
- [ ] More complete routines, snooze logic and editable saved alarms.

## Batch 8 — Testing and accessibility
- [x] Add initial unit tests for alarm formatting, repeat detection and message variants.
- [ ] Run Gradle build and tests in CI.
- [ ] Physical-device testing, accessibility and performance review.

## Batch 9 — Web companion
- [ ] Next.js companion; browser alarms remain best-effort only.

## Batch 10 — Optional accounts and sync
- [ ] Consider cloud sync only after the offline Android experience is reliable.

## Batch 11 — Release preparation
- [ ] App icon, onboarding, privacy disclosures, signing and distribution.

> Important: This is still an early prototype. Alarm storage uses SharedPreferences rather than Room. The default ringtone is used rather than a selectable sound library. Android background execution and audio delivery have not yet been validated on real devices, so do not rely on this build for critical alarms until reliability work and testing are complete.
