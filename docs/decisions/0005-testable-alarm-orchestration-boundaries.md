# 0005 — Testable alarm orchestration boundaries

- Status: Accepted
- Date: 2026-08-29

## Context

The original MVP coupled configuration persistence, Android alarm registration, and restore broadcasts directly to concrete classes. The behavior worked, but reliable tests could not isolate DataStore recreation, token generation, scheduled-versus-test delivery, or system restore actions without installing the whole app. That made changes to the highest-risk alarm boundaries difficult to review safely.

## Decision

Keep the existing single-module architecture and persistent schema, but introduce three narrow internal contracts:

- `AlarmConfigStore` owns configuration reads, complete saves, and enabled-state changes.
- `AlarmScheduling` owns production scheduling, isolated test scheduling, and cancellation.
- `AlarmRestoreCoordinator` contains the Android-free decision about whether a delivered alarm or supported system action should schedule the next enabled occurrence.

`AlarmRepository` remains the production DataStore implementation and accepts an injected DataStore and token factory for isolated tests. `AlarmScheduler` remains the Android `AlarmManager` implementation. Receivers delegate only the restore decision. The foreground ringing service remains the sole dismissal authority and still re-reads the persisted opaque credential before stopping.

No preference key, credential format, permission, dependency, component exposure, or external product behavior changes as part of this boundary.

## Consequences

- Persistence compatibility and restore decisions can be exercised deterministically without mocking Android framework objects.
- Production wiring stays small and uses the same existing implementations.
- Interfaces are intentionally internal; they are test seams, not a new public API or architectural layer.
- Android delivery, foreground-service resources, and OEM behavior still require instrumented, emulator, and physical-device evidence.

## Verification

JVM tests cover scheduled/test delivery and every supported restore action for enabled and disabled configurations. Instrumented tests recreate isolated DataStores, preserve legacy credentials, safely recover corrupt non-sensitive values, verify Service credential rejection/acceptance, observe resource cleanup, and exercise Activity reconstruction. A guarded emulator probe kills the established ringing process and requires `START_STICKY` plus launcher routing to recover. The repository host and device gates remain mandatory.
