# WakeVoice

**A voice-first alarm and reminder app.**

WakeVoice lets people create alarms that speak custom messages, play selected sounds, and remind them about everyday activities.

## Product direction

- Android-first alarm experience with reliable local scheduling.
- Companion web application for managing alarms and preferences.
- Local-first: core alarms work without an account or internet connection.
- Cloud sync is optional and can be added later.

## Planned capabilities

- Multiple alarms, labels, repeat days, snooze and dismiss.
- Custom spoken messages using device text-to-speech.
- Selectable installed voices and speech settings.
- Custom audio/ringtones and personal recordings.
- Random message sets, categories and motivational reminders.
- Web companion and optional cross-device synchronization.

## Repository layout

- `android/` — native Android app (Kotlin, Jetpack Compose, Room).
- `web/` — companion web app (planned).
- `docs/` — product requirements, architecture and delivery plan.

## Development status

**Batch 1 — Foundation:** project structure and technical decisions.

The first Android milestone is a local alarm flow: create, save, list, edit/delete, and trigger a spoken message. Exact-alarm permissions, reboot recovery, audio focus and Android background restrictions will be handled as part of the alarm engine.

## Important platform note

Android's alarm and notification behavior varies by OS version and device manufacturer. WakeVoice will request only necessary permissions, explain exact-alarm access where required, and be tested on real devices. Browser alarms cannot guarantee delivery when the browser is closed; Android is the reliable alarm surface.

## License

Not selected yet.
