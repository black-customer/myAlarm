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
- Configuration, scheduling, and restore behavior now use narrow internal contracts; DataStore/token injection and a shared restore coordinator make persistence and system transitions independently testable.
- Service resource state is observable for lifecycle tests without moving dismissal authority out of the Service.
- Candidate source is `0.2.0-alpha.2` (`versionCode 3`), but distribution now also fails closed on a checked physical-device evidence record.
- ADR 0006 keeps Android Force stop as the disclosed alpha emergency action and forbids an in-app bypass.
- Repository contract, architecture/testing/development docs, ADRs, technical debt register, changelog, contribution workflow, local gate, CI, Dependabot, PR template, and repository QA skill.

## Current verified evidence

- Repository quality gate: passed on 2026-08-29 using Gradle 8.14.3 and JDK 17; project guardrails, dependency-merged offline manifest policy, Android Lint, and debug packaging passed with no Lint baseline change.
- Local JVM tests: 25 passed, 0 failed, 0 skipped.
- Android 16 emulator instrumented tests: 23 passed, 0 failed, 0 skipped on `xiahua_test` (`sdk_gphone64_x86_64`, API 36).
- Persistence/restore integration: repository recreation and malformed legacy fields preserve valid credentials and never enable an alarm; every supported restore action and scheduled/test delivery distinction is automated.
- Service integration: blank/wrong credentials keep notification, ringing, sound, vibration, and wake lock active; the exact persisted credential stops once and releases those resources plus an active exit-guard overlay.
- Stable-signer emulator upgrade probe: an internal version-code-2 fixture upgraded with `adb install -r` to version code 3 and retained time, weekdays, enabled/configured state, task type, label, and the exact NFC credential.
- Android 16 process-death probe: a real AlarmManager test established the foreground Service, the debuggable app process was killed, Android restarted the `START_STICKY` Service under a new PID, and launching UpLock resumed `AlarmRingingActivity`.
- Android 16 one-minute manual tests: unlocked delivery produced a high-priority ongoing notification and app-launch fallback; locked delivery woke the emulator and resumed the QR challenge Activity.
- Android 16 manual exit-guard smoke: Home displayed one full-screen guard; tap returned immediately; Recents returned to the challenge page after two seconds; swiping the task card left the process and foreground ringing service alive, retained one guard window, and returned to the challenge page. Screen-off cleared the guard, and denied overlay access left the foreground service and ongoing notification active without a guard window.
- Android Lint: passed with new warnings treated as errors; one known `OldTargetApi` item remains in the checked-in baseline.
- Signed alpha APK: `dist/UpLock-alpha-0.2.0-alpha.1.apk`, version code 2, 2,496,328 bytes, SHA-256 `135A030CB5C61F5F872BA9379A841742F8967E346B5A41854F412F8F40E8AD9A`; signer SHA-256 `3C4DEEADC1A12FA36C605A6D9BC012BA82B11DE5AF83695C4925AC4A1A5CAB49`.
- Alpha.2 distribution gate: correctly rejects the current `BLOCKED` evidence record; `dist/UpLock-alpha-0.2.0-alpha.2.apk` has not been generated.
- Android 16 upgrade smoke installed a version-code-1 APK signed by the recovered certificate, created a package-data marker, replaced it with the signed version-code-2 release, retained the marker, and launched `MainActivity` successfully.
- Detailed evidence is recorded in `docs/evidence/2026-08-23/reliability-alpha.md`, `docs/evidence/2026-08-24/alarm-entry-fix.md`, `docs/evidence/2026-08-28/ringing-exit-guard.md`, `docs/evidence/2026-08-29/sideload-signing-recovery.md`, and `docs/evidence/2026-08-29/reliability-alpha2-automation.md`; `alpha2-release-gate.md` remains deliberately blocked.

## Not yet verified

- The complete checklist on an Android 12+ physical device.
- Physical QR camera ergonomics and NFC tag read/write/dismissal reliability.
- Overnight exact delivery, reboot recovery, battery saver, and major OEM background restrictions.
- Reproduction and acceptance on the physical phone that originally exposed the missing challenge-page problem.
- Physical-device exit-guard coverage for OEM one-key cleanup, permission revocation, lock screen, incoming calls, power menu, QR, and NFC.
- In-place installation of the recovered-signature alpha on the owner's physical phone; emulator upgrade compatibility is verified, but the installed phone certificate has not been read directly.
- Bash/CI execution of the new cross-platform release and upgrade scripts; Bash is unavailable on the current Windows host.
- Encrypted repository-external/off-machine backup of the stable signing key.
- CI execution on a remote GitHub repository; the workflow is configured but has not run remotely.

## Next milestone

Complete reliability alpha, in this order:

1. Connect the owner's phone by USB/ADB and capture brand, model, Android/build, installed version, and installed certificate before changing the package.
2. Apply a stable-signed candidate with `adb install -r` without uninstalling and confirm time, weekdays, enabled state, task type, and original QR/NFC credential remain present.
3. Run the full QR and exit-guard checklist on that phone: bright/locked/background delivery, pre-trigger task swipe, Home, Recents, task swipe, one-key cleanup, notifications/launcher, keys, calls, power menu, lock screen, and runtime overlay revocation.
4. Record wrong ordinary QR, wrong UpLock QR, and wrong NFC dismissal count as zero; complete one correct QR stop and explicitly mark real NTAG NFC as passed or not completed.
5. Test reboot, timezone, battery saver, and an overnight alarm; record OEM limitations rather than adding unverified keep-alive behavior.
6. Record the encrypted off-machine signing-key backup, complete the release evidence file, then and only then run the alpha build script to create the single allowed alpha.2 APK.

Update this file after each milestone. Do not move an item from “not yet verified” based only on compilation or emulator evidence.
