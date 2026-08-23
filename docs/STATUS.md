# Project status

- Last updated: 2026-08-23
- Product stage: functional MVP; safe-iteration baseline established; reliability alpha is next
- Distribution target: sideloaded APK only; app-store work is deferred

## Implemented

- One weekday-repeating exact alarm.
- Lock-screen foreground ringing with looping sound and vibration.
- QR and NFC challenge binding with opaque local credentials.
- Challenge-gated dismissal and restore scheduling for key system events.
- Permission onboarding and one-time alarm smoke test.
- Offline-only persistence with no Internet permission.
- Repository contract, architecture/testing/development docs, ADRs, technical debt register, changelog, contribution workflow, local gate, CI, Dependabot, PR template, and repository QA skill.

## Current verified evidence

- Repository quality gate: passed on 2026-08-23 using Gradle 8.14.3 and JDK 17.
- Local JVM tests: 6 passed, 0 failed, 0 skipped.
- Android Lint: passed with new warnings treated as errors; one known `OldTargetApi` item remains in the checked-in baseline.
- Debug APK: `app/build/outputs/apk/debug/app-debug.apk`, 35,505,409 bytes, SHA-256 `38CDB7D8921CE5D40C0D3EFC2DAADA51C767BC417C1CDDFAF41027904CEB1B69`.
- Initial Android 16 emulator smoke evidence exists for onboarding, home, and ringing screens.

## Not yet verified

- The complete checklist on an Android 12+ physical device.
- Physical QR camera ergonomics and NFC tag read/write/dismissal reliability.
- Overnight exact delivery, reboot recovery, battery saver, and major OEM background restrictions.
- Automated Compose/instrumented tests and process-death integration tests.
- CI execution on a remote GitHub repository; the workflow is configured but has not run remotely.

## Next milestone

Reliability alpha, in this order:

1. Push the initial local Git baseline and enable the configured CI on a remote repository.
2. Split `MainApp.kt` before adding a major UI flow.
3. Add a focused `androidTest` suite for persistence, navigation, service intents, and dismissal authorization.
4. Run and record the complete QR/NFC physical-device acceptance checklist.
5. Design the controlled emergency recovery policy in a new ADR.

Update this file after each milestone. Do not move an item from “not yet verified” based only on compilation or emulator evidence.
