# WakeVoice — Architecture

## Principles

1. **Local-first:** alarms are stored on the Android device.
2. **Reliable scheduling:** the alarm scheduler is separate from UI screens.
3. **Replaceable engines:** speech and audio playback are behind small interfaces.
4. **Optional cloud:** sync can be introduced without making local alarms depend on a server.

## Planned repository architecture

```text
WakeVoice/
├── android/
│   ├── app/
│   │   └── src/main/
│   │       ├── java/.../
│   │       │   ├── data/          # Room entities, DAO, repository
│   │       │   ├── alarm/         # AlarmManager, receivers, boot recovery
│   │       │   ├── audio/         # Ringtone playback
│   │       │   ├── speech/        # TextToSpeech engine
│   │       │   └── ui/            # Compose screens and state
│   │       └── AndroidManifest.xml
│   └── build.gradle.kts
├── web/                           # Next.js companion (later)
└── docs/
```

## Android components

- **Jetpack Compose:** UI.
- **Room:** persistent local alarm data.
- **AlarmManager:** schedule alarm events; use exact alarms only when justified and permitted.
- **BroadcastReceiver:** receive alarm and boot/time-change events.
- **Foreground service / notification:** use only where needed for active alarm playback and comply with current Android foreground-service rules.
- **TextToSpeech:** on-device speech using installed TTS voices.
- **Media3 or platform audio APIs:** ringtone playback; choose after the playback requirements are implemented and tested.

## Alarm flow

```text
Compose UI
   ↓
Alarm Repository (Room)
   ↓
Alarm Scheduler
   ↓
Android AlarmManager
   ↓
Alarm Receiver
   ↓
Alarm presentation + sound / speech
   ↓
Dismiss or snooze → update state and schedule next occurrence
```

## Reliability notes

- AlarmManager schedules are cleared on reboot; a boot receiver must restore enabled alarms.
- Recalculate alarms after wall-clock or time-zone changes.
- Android exact-alarm access and notification permissions vary by OS version and app eligibility.
- Do not assume a background service can run indefinitely.
- Test locked-screen behavior, Doze, reboot, permission denial and OEM battery restrictions on physical devices.
- Prevent duplicate alarms by using stable request codes/IDs and idempotent scheduling.

## Web companion

The web app can manage data and offer best-effort browser reminders. Browser APIs cannot guarantee alarms when the browser is closed or the device restricts background activity.

## Future optional sync

A backend may later provide identity, encrypted/controlled cloud backup and synchronization. The local repository remains the source of immediate Android scheduling, and sync must reconcile changes rather than directly replacing alarm delivery.
