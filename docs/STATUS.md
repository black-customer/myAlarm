# Project status

- Last updated: 2026-08-29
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
- Ringing-only exit protection now uses explicitly granted overlay access: Home shows a two-second/tap guard, task removal keeps the foreground service alive, and system notification/prompt feedback remains visible where Recents renders above ordinary overlays.
- Sideloaded tester builds now use one recovered stable certificate, monotonic version codes, and a fail-closed packaging script that rejects an unexpected signer.
- Repository contract, architecture/testing/development docs, ADRs, technical debt register, changelog, contribution workflow, local gate, CI, Dependabot, PR template, and repository QA skill.

## Current verified evidence

- Repository quality gate: passed on 2026-08-29 using Gradle 8.14.3 and JDK 17.
- Local JVM tests: 21 passed, 0 failed, 0 skipped.
- Android 16 emulator instrumented tests: 17 passed, 0 failed, 0 skipped on `xiahua_test` (`sdk_gphone64_x86_64`, API 36).
- Android 16 one-minute manual tests: unlocked delivery produced a high-priority ongoing notification and app-launch fallback; locked delivery woke the emulator and resumed the QR challenge Activity.
- Android 16 manual exit-guard smoke: Home displayed one full-screen guard; tap returned immediately; Recents returned to the challenge page after two seconds; swiping the task card left the process and foreground ringing service alive, retained one guard window, and returned to the challenge page. Screen-off cleared the guard, and denied overlay access left the foreground service and ongoing notification active without a guard window.
- Android Lint: passed with new warnings treated as errors; one known `OldTargetApi` item remains in the checked-in baseline.
- Signed alpha APK: `dist/UpLock-alpha-0.2.0-alpha.1.apk`, version code 2, 2,496,328 bytes, SHA-256 `135A030CB5C61F5F872BA9379A841742F8967E346B5A41854F412F8F40E8AD9A`; signer SHA-256 `3C4DEEADC1A12FA36C605A6D9BC012BA82B11DE5AF83695C4925AC4A1A5CAB49`.
- Android 16 upgrade smoke installed a version-code-1 APK signed by the recovered certificate, created a package-data marker, replaced it with the signed version-code-2 release, retained the marker, and launched `MainActivity` successfully.
- Detailed evidence is recorded in `docs/evidence/2026-08-23/reliability-alpha.md`, `docs/evidence/2026-08-24/alarm-entry-fix.md`, `docs/evidence/2026-08-28/ringing-exit-guard.md`, and `docs/evidence/2026-08-29/sideload-signing-recovery.md`.

## Not yet verified

- The complete checklist on an Android 12+ physical device.
- Physical QR camera ergonomics and NFC tag read/write/dismissal reliability.
- Overnight exact delivery, reboot recovery, battery saver, and major OEM background restrictions.
- DataStore/process-death and verified service-dismissal integration tests.
- Reproduction and acceptance on the physical phone that originally exposed the missing challenge-page problem.
- Physical-device exit-guard coverage for OEM one-key cleanup, permission revocation, lock screen, incoming calls, power menu, QR, and NFC.
- In-place installation of the recovered-signature alpha on the owner's physical phone; emulator upgrade compatibility is verified, but the installed phone certificate has not been read directly.
- CI execution on a remote GitHub repository; the workflow is configured but has not run remotely.

## Next milestone

Complete reliability alpha, in this order:

1. Install the recovered-signature alpha over the existing physical-phone copy without uninstalling and confirm its alarm/QR configuration remains present.
2. Run the new exit-guard checklist on that phone, including Home, Recents, task swipe, one-key cleanup, calls, power menu, and permission revocation.
3. Add DataStore/process-recreation and scheduler/service integration coverage.
4. Run and record the complete QR/NFC, lock-screen, audio/vibration, exact-alarm, and reboot checklist on an Android 12+ physical device.
5. Design the controlled emergency recovery policy in a new ADR before adding any bypass behavior.
6. Push the local Git history and enable the configured CI when a remote repository is selected.

Update this file after each milestone. Do not move an item from “not yet verified” based only on compilation or emulator evidence.
