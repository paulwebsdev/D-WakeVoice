# WakeVoice — Development Plan

## Batch 1 — Foundation
- [x] Define product direction and local-first approach.
- [x] Establish repository layout and architecture documentation.
- [ ] Add Android build scaffold and verify build environment.

## Batch 2 — Android UI foundation
- Home screen and navigation.
- Alarm list and empty state.
- Design tokens, reusable components and responsive layouts.

## Batch 3 — Alarm data and management
- Room database and alarm model.
- Create/edit/delete/toggle alarms.
- Repeat days, labels and snooze settings.

## Batch 4 — Speech engine
- TextToSpeech initialization and lifecycle.
- Installed voice selection, preview, rate and pitch.
- Spoken message editor and validation.

## Batch 5 — Ringtones and recordings
- Per-alarm sound selection.
- Audio preview and playback.
- Personal recording support.

## Batch 6 — Android alarm reliability
- AlarmManager scheduling and receiver.
- Notification and exact-alarm permission flow.
- Reboot/time-change recovery, locked-screen behavior and duplicate prevention.

## Batch 7 — Advanced reminders
- Random message sets.
- Categories, presets and motivational reminders.
- Smarter snooze and alarm routines.

## Batch 8 — Testing and accessibility
- Unit and instrumentation tests.
- Physical-device reliability testing.
- Accessibility, battery and performance review.

## Batch 9 — Web companion
- Next.js app shell and alarm management UI.
- Clear best-effort browser reminder limitations.

## Batch 10 — Optional accounts and sync
- Decide whether cloud sync is worth operating.
- Add authentication, backup and conflict-safe synchronization only if needed.

## Batch 11 — Release preparation
- App icon, onboarding, privacy disclosures and store assets.
- Release builds, signing and distribution.
