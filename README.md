# WakeVoice

**A voice-first alarm and reminder app.**

WakeVoice lets people create alarms that speak custom messages, play selected sounds, and remind them about everyday activities.

## Product direction

- Android-first alarm experience with local scheduling and offline storage.
- Companion web application for managing alarms and testing browser speech.
- Local-first: Android alarms do not require an account or internet connection.
- Cloud sync is optional and can be added later.

## Current capabilities

- Multiple alarms, labels, repeat days, enable/disable, edit and delete.
- Custom spoken messages and random message variants.
- Installed Android text-to-speech voices, preview and speech-speed preferences.
- Per-alarm ringtone selection.
- Optional personal voice recording stored privately on the device.
- Configurable snooze (1–30 minutes), dismiss and full-screen ringing interface.
- Alarm restore after reboot, time changes, app update and exact-alarm permission changes.
- Responsive web companion with local browser storage and speech preview.

## Repository layout

- `android/` — native Android app (Kotlin, Jetpack Compose, SharedPreferences/JSON local persistence).
- `web/` — companion web app.
- `docs/` — product requirements, architecture and delivery plan.

## Platform notes

Android is the primary alarm surface. The app uses Android alarm scheduling and foreground playback, but exact-alarm access, notifications, full-screen intent access and battery restrictions must be configured/tested on the target phone. Device manufacturers can still affect background delivery.

The web companion is a management and preview experience. Browser alarms are best-effort and cannot be guaranteed when the browser is closed or suspended.

## Development status

WakeVoice is an early prototype. A previous Android CI build passed unit tests and APK assembly. The latest personal voice recording and alarm recovery batch still needs a fresh CI confirmation and real-device testing before the app should be trusted for important alarms.

## License

Not selected yet.
