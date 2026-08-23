# UpLock architecture

## Context

UpLock is a single-module native Android application. It is deliberately offline-first: alarm configuration and challenge credentials stay on the device, and the manifest has no network permission. The near-term target is a dependable sideloaded alpha.

## Dependency direction

```text
Compose UI / Activities
        |
        v
MainViewModel ----> AlarmScheduler
        |
        v
AlarmRepository ----> DataStore preferences

AlarmManager -> AlarmReceiver -> AlarmRingingService -> AlarmRingingActivity
                                               |
                                               v
                                  QR / NFC credential verifier
```

Higher layers may depend on lower-level abstractions. Persistence and scheduling must not depend on Compose UI. Pure time calculations must remain Android-free so they can run as local JVM tests.

## Components

- `data/AlarmConfig.kt`: immutable configuration model, including time, selected weekdays, enabled state, challenge type, and bound credential.
- `data/AlarmRepository.kt`: local persistence and the source of truth for configuration.
- `alarm/AlarmTimeCalculator.kt`: pure calculation of the next eligible trigger.
- `alarm/AlarmScheduler.kt`: translates persisted configuration into `AlarmManager` operations.
- `alarm/AlarmReceiver.kt`: starts the foreground ringing service when a scheduled broadcast arrives.
- `alarm/AlarmRingingService.kt`: owns active sound, vibration, foreground notification, and ringing lifecycle.
- `AlarmRingingActivity.kt`: lock-screen challenge host. Successful credential verification is the normal dismissal boundary.
- `challenge/`: QR and NFC encoding/decoding. QR frames are decoded locally with ZXing; no ML telemetry SDK is present. The payload is a random opaque credential, not personal or location data.
- `ui/`: Compose presentation, onboarding, home/settings, and ringing screens.

## Critical state flows

### Configure and schedule

1. UI emits a user event.
2. `MainViewModel` validates and persists configuration through `AlarmRepository`.
3. `AlarmScheduler` cancels stale pending intents and schedules the next exact occurrence.
4. UI renders persisted state and the calculated next trigger.

### Ring and dismiss

1. `AlarmManager` invokes `AlarmReceiver`.
2. The receiver starts `AlarmRingingService` as a foreground service.
3. The service starts sound/vibration and presents the full-screen ringing activity.
4. QR/NFC parsing produces a candidate credential.
5. The Activity authorizer accepts only an exact match and only once.
6. The Activity passes the candidate credential to the non-exported ringing service.
7. The service re-reads the persisted credential and independently verifies it before stopping.
8. Verified completion releases ringing resources, then schedules the next occurrence.

### Restore

`RestoreAlarmReceiver` recalculates scheduling after boot, time or timezone changes, package replacement, and exact-alarm permission changes. Restore must read persisted state rather than activity memory.

## Architectural rules

- Offline-first and challenge-gated dismissal are hard product constraints; see ADRs 0001 and 0002.
- UI state is immutable and follows unidirectional data flow.
- System boundaries are wrapped so core decisions can be unit-tested without Android.
- New persistent keys need compatible defaults and, when semantics change, a migration.
- New exported components, permissions, services, receivers, or background strategies require explicit security review.
- A major new UI flow must not be added to `MainApp.kt`; split existing screen responsibilities first.

## Current limitations

- One repeating alarm only.
- No controlled emergency recovery workflow yet.
- No automated instrumented test suite yet; device-sensitive behavior is covered by the manual acceptance checklist.
- Android OEM battery and lock-screen behavior still needs a physical-device matrix.

Tracked remediation lives in `TECH_DEBT.md` rather than being hidden in feature work.
