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

AlarmManager(setAlarmClock) -> AlarmReceiver -> AlarmRingingService
                                                    |
                                  full-screen / heads-up notification
                                  + temporary exit-guard overlay
                                                    |
                                                    v
                                       AlarmRingingActivity
                                                    |
                                                    v
                                       QR / NFC verifier
```

Higher layers may depend on lower-level abstractions. Persistence and scheduling must not depend on Compose UI. Pure time calculations must remain Android-free so they can run as local JVM tests.

## Components

- `data/AlarmConfig.kt`: immutable configuration model, including time, selected weekdays, enabled state, challenge type, and bound credential.
- `data/AlarmRepository.kt`: local persistence and the source of truth for configuration.
- `alarm/AlarmTimeCalculator.kt`: pure calculation of the next eligible trigger.
- `alarm/AlarmScheduler.kt`: translates persisted configuration into alarm-clock operations; production and test PendingIntents are isolated.
- `alarm/AlarmReceiver.kt`: starts the foreground ringing service when a scheduled broadcast arrives.
- `alarm/AlarmRingingService.kt`: owns active sound, vibration, foreground notification, and ringing lifecycle; exposes process-local ringing state for UI routing only.
- `alarm/AlarmExitGuardController.kt`: owns the temporary `TYPE_APPLICATION_OVERLAY` shown after a user-initiated Home/Recents exit while ringing. It can only reopen the challenge activity.
- `AlarmRingingActivity.kt`: lock-screen challenge host. Successful credential verification is the normal dismissal boundary.
- `challenge/`: QR and NFC encoding/decoding. QR frames are decoded locally with ZXing; no ML telemetry SDK is present. The payload is a random opaque credential, not personal or location data.
- `ui/`: Compose presentation, onboarding, home/settings, and ringing screens.

## Critical state flows

### Configure and schedule

1. UI emits a user event.
2. `MainViewModel` validates and persists configuration through `AlarmRepository`.
3. `AlarmScheduler` cancels stale production pending intents and registers the next occurrence with `setAlarmClock`.
4. UI renders persisted state and the calculated next trigger.

### Ring and dismiss

1. `AlarmManager` invokes `AlarmReceiver`.
2. The receiver starts `AlarmRingingService` as a foreground service.
3. The service starts sound/vibration and posts an ongoing alarm notification with full-screen, content, and action entry points.
4. Android may launch the full-screen Activity while locked; while unlocked it may show a heads-up notification. Opening UpLock while the process is ringing also routes to the challenge Activity.
5. If the unlocked user deliberately leaves for Home/Recents and overlay access is granted, the service shows one exit guard that returns only to the challenge Activity after a tap or two seconds.
6. QR/NFC parsing produces a candidate credential.
7. The Activity authorizer accepts only an exact match and only once.
8. The Activity passes the candidate credential to the non-exported ringing service.
9. The service re-reads the persisted credential and independently verifies it before stopping.
10. Verified completion releases ringing and overlay resources; production delivery has already scheduled the next occurrence.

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
- Instrumented coverage exists for the initial alarm delivery and UI routing boundaries; process-death and physical-device coverage remain incomplete.
- Android OEM battery and lock-screen behavior still needs a physical-device matrix.
- Application overlays cannot prevent force-stop, power-off, uninstall, permission revocation, or every OEM task cleaner.

Tracked remediation lives in `TECH_DEBT.md` rather than being hidden in feature work.
