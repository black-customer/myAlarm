# Ringing exit-guard evidence — 2026-08-28

## Scope

This change adds a ringing-only escape deterrent. With explicit `SYSTEM_ALERT_WINDOW` access, leaving the challenge Activity asks the foreground ringing service to show one full-screen, touchable overlay. A tap or the fixed two-second countdown only reopens `AlarmRingingActivity`; it cannot dismiss, snooze, or reveal the stored challenge credential.

The service remains non-exported, declares `stopWithTask=false`, returns `START_STICKY`, and keeps the ongoing alarm notification. Camera permission flow, lock screen, screen-off, non-normal audio modes such as calls, verified dismissal, permission revocation, and service teardown hide or suppress the guard.

## Automated evidence

- Required host gate: `powershell -ExecutionPolicy Bypass -File scripts/verify.ps1` passed on Windows with JDK 17 and Gradle 8.14.3.
- Repository policy and dependency-merged manifest checks passed. The final manifest remains offline-only; `SYSTEM_ALERT_WINDOW` is the only new permission and is documented in ADR 0003.
- JVM: 21 passed, 0 failed, 0 skipped. Three new tests cover guard eligibility, idempotent repeated leave events, and cleanup/restart behavior.
- Android 16 instrumented: 17 passed, 0 failed, 0 skipped on `xiahua_test` (`sdk_gphone64_x86_64`, API 36).
- Instrumented coverage checks the special permission declaration, non-exported ringing service, `stopWithTask=false`, readiness UI/callbacks, real-test gating, and truthful ringing fallback copy.
- Android Lint and debug assembly passed. The checked-in Lint baseline was not regenerated or enlarged. The time-dependent `GradleDependency` freshness detector is narrowly disabled because dependency upgrades are pinned, reviewed separately, and tracked by Dependabot plus TD-006.
- Debug APK: 13,410,207 bytes; SHA-256 `A0CCEA5DDDA3B289B9DFADE4CDC8C48178FACB58D0CDA4934FAC1F3BE1BB950D`.

## Android 16 emulator smoke

- With overlay access granted, pressing Home while an immediate preview rang displayed one full-screen UpLock guard with the required challenge-only copy and two-second countdown.
- Tapping the Home guard immediately resumed `AlarmRingingActivity`.
- Entering Recents retained the ongoing alarm notification and returned to `AlarmRingingActivity` after the two-second countdown.
- Android 16 SystemUI draws the Recents surface above an ordinary `TYPE_APPLICATION_OVERLAY`; therefore the full custom guard is not guaranteed to be visually above Recents. UpLock keeps system-visible notification/prompt feedback and still attempts the countdown return. This is a platform boundary, not a claim that Recents can be blocked.
- Swiping the UpLock task card left the app process alive, kept `AlarmRingingService` in foreground state with its ongoing notification, retained exactly one `UpLock alarm exit guard` window, and resumed `AlarmRingingActivity` after the countdown.
- A screen-off event removed the guard window. The alarm Activity immediately woke this emulator again, so this is cleanup evidence rather than a claim about physical lock-screen behavior.
- With overlay access denied during ringing, no guard window appeared; the process, foreground ringing service, and ongoing high-importance alarm notification remained active. Regranting the permission restored eligibility without changing alarm configuration.
- No tested leave path changed the challenge completion state or invoked dismissal.

## Evidence boundary

No physical device was used. OEM task cleaners may kill the process despite Android's foreground-service rules, and third-party apps cannot block force-stop, power-off, reboot, uninstall, or every system window. A real phone must still verify Home/Recents navigation styles, task swipe, one-key cleanup, lock screen, incoming calls, power menu, runtime overlay-permission revocation, QR scanning, and NFC tag completion. Until that checklist passes, this work is only “implemented and verified by automated tests plus an Android 16 emulator,” not proof that clearing the background is impossible on the reporting phone.
