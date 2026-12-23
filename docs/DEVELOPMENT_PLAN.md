# WakeVoice — Development Plan

## Batch 1 — Foundation
- [x] Define product direction and local-first approach.
- [x] Establish repository layout and architecture documentation.
- [x] Add the initial Android Gradle/Compose scaffold.
- [ ] Verify the Android build on a real build runner.

## Batch 2 — Android UI foundation
- [x] Build the first home dashboard with date/time and alarm count.
- [x] Add an alarm list, empty state and create-alarm dialog.
- [ ] Refine navigation, visual system and accessibility.

## Batch 3 — Alarm data and management
- [x] Add an alarm model and local persistence.
- [x] Add create, delete and enable/disable controls.
- [x] Schedule a one-time alarm for its next occurrence.
- [ ] Add edit, repeat days, snooze and Room migration.

## Batch 4 — Speech engine
- [x] Add a basic Android TextToSpeech controller.
- [x] Add a spoken-voice test action and speak the saved alarm message.
- [ ] Add engine lifecycle management, installed voice selection, preview, rate/pitch controls and style presets.

## Batch 5 — Ringtones and recordings
- [ ] Per-alarm sound selection, audio preview and personal recording support.

## Batch 6 — Android alarm reliability
- [x] Add AlarmManager scheduling and a broadcast receiver.
- [ ] Add notification and exact-alarm permission onboarding.
- [ ] Add reboot/time-change recovery, locked-screen behavior, foreground playback and duplicate prevention.
- [ ] Test behavior across Android versions and device manufacturers.

## Batch 7 — Advanced reminders
- [ ] Random message sets, categories, presets and motivational reminders.
- [ ] Smarter snooze and alarm routines.

## Batch 8 — Testing and accessibility
- [ ] Unit and instrumentation tests.
- [ ] Physical-device reliability testing.
- [ ] Accessibility, battery and performance review.

## Batch 9 — Web companion
- [ ] Next.js app shell and alarm management UI.
- [ ] Clearly explain best-effort browser reminder limitations.

## Batch 10 — Optional accounts and sync
- [ ] Decide whether cloud sync is worth operating.
- [ ] Add authentication, backup and conflict-safe synchronization only if needed.

## Batch 11 — Release preparation
- [ ] App icon, onboarding, privacy disclosures and store assets.
- [ ] Release builds, signing and distribution.

> Status note: Batches 2–4 are an initial implementation, not a release-ready alarm system. The current alarm persistence uses SharedPreferences (not Room), and alarms are one-shot. The app has not yet been compiled or tested on a device.
