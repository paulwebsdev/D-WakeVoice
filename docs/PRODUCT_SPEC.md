# WakeVoice — Product Specification

## 1. Product vision

Create a polished alarm and reminder app that can speak useful, user-written messages instead of relying only on a generic ringtone.

Example: a user creates an alarm named **Eat**, sets it for 1:00 PM, and writes: “It's time to eat. Take a break and have lunch.”

## 2. Target platforms

### Android
The primary alarm experience. Core alarms, saved messages, downloaded audio and supported text-to-speech must work offline.

### Web
A companion experience for managing alarm collections and preferences. Web scheduling is best-effort only; it must never be presented as a guaranteed replacement for Android alarms when the browser is closed.

## 3. Core user journeys

1. Open WakeVoice and see upcoming alarms.
2. Create an alarm with time, label and enabled state.
3. Choose spoken text, voice settings and optional ringtone.
4. Set repeat days and snooze behavior.
5. Save the alarm locally.
6. At the scheduled time, the device presents the alarm and plays its sound/message.
7. Dismiss or snooze; recurring alarms are scheduled again.

## 4. Functional requirements

### Alarm management
- Create, view, edit, enable/disable and delete alarms.
- Support one-time and selected weekday repeats.
- Support a label, time, sound, spoken message and snooze duration.
- Show next occurrence and enabled state.

### Speech
- Speak user-provided text through Android TextToSpeech.
- Allow selection from voices installed on the device.
- Allow speech rate and pitch settings.
- Provide a preview action.
- Clearly indicate that voice availability, accent and style depend on the device's installed TTS engine.
- Future: optional online AI voices and user-uploaded/generated audio.

### Audio
- Allow a ringtone/sound per alarm.
- Support a spoken message alone or combined with sound.
- Future: personal voice recordings, sound packs and message playlists.

### Reliability
- Persist alarms locally.
- Reschedule after device reboot and relevant time/time-zone changes.
- Handle exact-alarm access and notification permissions according to Android version.
- Provide clear setup guidance if required permissions are unavailable.
- Handle snooze, dismissal, duplicate delivery prevention and audio interruption.

### Web and sync (later)
- Web account and alarm management.
- Optional cloud backup and Android synchronization.
- Local Android alarms remain usable without signing in or connecting to the internet.

## 5. Non-functional requirements

- Mobile-first, accessible, responsive interface.
- Fast startup and low battery impact.
- Privacy-first: alarm data stays on-device unless the user opts into sync.
- No backend required for the first release.
- Graceful behavior when a selected voice or audio file is unavailable.

## 6. Out of scope for the first milestone

- AI voice generation.
- Mandatory accounts or subscriptions.
- Guaranteed browser alarms while a browser is closed.
- Cloud audio storage.
