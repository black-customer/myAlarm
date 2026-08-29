# UpLock architecture

## Context

UpLock is a single-module native Android application. It is deliberately offline-first: alarm configuration and challenge credentials stay on the device, and the manifest has no network permission. The near-term target is a dependable sideloaded alpha.

## Dependency direction

```text
Compose UI / Activities
        |
        v
MainViewModel ----> AlarmScheduling ----> AlarmScheduler
        |
        v
AlarmConfigStore ----> AlarmRepository ----> DataStore preferences

AlarmManager(setAlarmClock) -> AlarmReceiver -> AlarmRingingService
                                  |                 |
                                  v                 v
                        AlarmRestoreCoordinator   resource state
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
- `data/AlarmConfigStore.kt`: internal read/save/enable contract used by orchestration and ViewModel tests.
- `data/AlarmRepository.kt`: production DataStore implementation and the source of truth for configuration; accepts isolated DataStore/token injection without changing production storage.
- `alarm/AlarmTimeCalculator.kt`: pure calculation of the next eligible trigger.
- `alarm/AlarmScheduling.kt`: internal scheduling/cancellation contract.
- `alarm/AlarmScheduler.kt`: Android implementation that translates persisted configuration into alarm-clock operations; production and test PendingIntents are isolated.
- `alarm/AlarmRestoreCoordinator.kt`: Android-free restore decision shared by delivery and system restore receivers; only enabled production alarms are rescheduled.
- `alarm/AlarmReceiver.kt`: starts the foreground ringing service when a scheduled broadcast arrives.
- `alarm/AlarmRingingService.kt`: owns active sound, vibration, wake lock, foreground notification, overlay, and ringing lifecycle; exposes process-local ringing/resource state for UI routing and lifecycle verification only.
- `alarm/AlarmExitGuardController.kt`: owns the temporary `TYPE_APPLICATION_OVERLAY` shown after a user-initiated Home/Recents exit while ringing. It can only reopen the challenge activity.
- `AlarmRingingActivity.kt`: lock-screen challenge host. Successful credential verification is the normal dismissal boundary.
- `challenge/`: QR and NFC encoding/decoding. QR frames are decoded locally with ZXing; no ML telemetry SDK is present. The payload is a random opaque credential, not personal or location data.
- `ui/`: Compose presentation, onboarding, home/settings, and ringing screens.

## Critical state flows

### Configure and schedule

1. UI emits a user event.
2. `MainViewModel` validates and persists configuration through `AlarmRepository`.
3. `MainViewModel` calls the `AlarmScheduling` boundary; `AlarmScheduler` cancels stale production pending intents and registers the next occurrence with `setAlarmClock`.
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
10. Verified completion releases sound, vibration, wake lock, foreground notification, and overlay resources; production delivery has already scheduled the next occurrence.

### Restore

`AlarmRestoreCoordinator` applies one rule to production delivery and system restore: a production trigger schedules its next occurrence, a test trigger never does, and boot/time/timezone/package/exact-permission events reschedule only an enabled persisted alarm. Receivers use `goAsync()` and read persisted state rather than Activity memory.

## Architectural rules

- Offline-first and challenge-gated dismissal are hard product constraints; see ADRs 0001 and 0002.
- UI state is immutable and follows unidirectional data flow.
- System boundaries are wrapped so core decisions can be unit-tested without Android.
- New persistent keys need compatible defaults and, when semantics change, a migration.
- New exported components, permissions, services, receivers, or background strategies require explicit security review.
- A major new UI flow must not be added to `MainApp.kt`; split existing screen responsibilities first.

## Current limitations

- One repeating alarm only.
- Emergency recovery for this alpha is the deliberately disclosed Android Force stop path; no in-app bypass exists (ADR 0006).
- DataStore recreation, malformed legacy fields, Activity reconstruction, Service credential/resource lifecycle, and synthetic stable-signer upgrade probes are automated; physical-device process/OEM coverage remains incomplete.
- Android OEM battery and lock-screen behavior still needs a physical-device matrix.
- Application overlays cannot prevent force-stop, power-off, uninstall, permission revocation, or every OEM task cleaner.

Tracked remediation lives in `TECH_DEBT.md` rather than being hidden in feature work.
