# Project status

- Last updated: 2026-08-24
- Product stage: functional MVP; safe-iteration baseline established; reliability alpha in progress
- Distribution target: sideloaded APK only; app-store work is deferred

## Implemented

- One weekday-repeating exact alarm.
- Lock-screen foreground ringing with looping sound and vibration.
- QR and NFC challenge binding with opaque local credentials.
- Challenge-gated dismissal and restore scheduling for key system events.
- Permission onboarding and one-time alarm smoke test.
- Offline-only persistence with no Internet/network-state permission in the final merged APK.
- Activity and service independently verify the stored challenge credential before dismissal; completion is accepted once.
- Screen-level Compose UI split, local ZXing QR decoding, and host/device verification gates.
- Scheduled alarms use `setAlarmClock` and expose full-screen, ongoing-notification, and app-launch routes to the challenge page.
- Immediate preview and one-minute real delivery tests are separate; edit Back navigation and NFC hardware onboarding are implemented.
- Repository contract, architecture/testing/development docs, ADRs, technical debt register, changelog, contribution workflow, local gate, CI, Dependabot, PR template, and repository QA skill.

## Current verified evidence

- Repository quality gate: passed on 2026-08-24 using Gradle 8.14.3 and JDK 17.
- Local JVM tests: 18 passed, 0 failed, 0 skipped.
- Android 16 emulator instrumented tests: 14 passed, 0 failed, 0 skipped on `xiahua_test` (`sdk_gphone64_x86_64`, API 36).
- Android 16 one-minute manual tests: unlocked delivery produced a high-priority ongoing notification and app-launch fallback; locked delivery woke the emulator and resumed the QR challenge Activity.
- Android Lint: passed with new warnings treated as errors; one known `OldTargetApi` item remains in the checked-in baseline.
- Debug APK: `app/build/outputs/apk/debug/app-debug.apk`, 34,741,287 bytes, SHA-256 `62CE49457571169CACA226E0D6DC6D40AD781E64D5C5F19DBEB0F875FF55F798`.
- Detailed evidence is recorded in `docs/evidence/2026-08-23/reliability-alpha.md` and `docs/evidence/2026-08-24/alarm-entry-fix.md`.

## Not yet verified

- The complete checklist on an Android 12+ physical device.
- Physical QR camera ergonomics and NFC tag read/write/dismissal reliability.
- Overnight exact delivery, reboot recovery, battery saver, and major OEM background restrictions.
- DataStore/process-death and verified service-dismissal integration tests.
- Reproduction and acceptance on the physical phone that originally exposed the missing challenge-page problem.
- CI execution on a remote GitHub repository; the workflow is configured but has not run remotely.

## Next milestone

Complete reliability alpha, in this order:

1. Add DataStore/process-recreation and scheduler/service integration coverage.
2. Run and record the complete QR/NFC, lock-screen, audio/vibration, exact-alarm, and reboot checklist on an Android 12+ physical device.
3. Design the controlled emergency recovery policy in a new ADR before adding any bypass behavior.
4. Push the local Git history and enable the configured CI when a remote repository is selected.

Update this file after each milestone. Do not move an item from “not yet verified” based only on compilation or emulator evidence.
