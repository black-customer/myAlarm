---
name: uplock-android-qa
description: Verify UpLock Android changes and report release-readiness evidence without overstating reliability. Use for this repository when asked to build, test, review, validate, smoke-test, prepare a handoff, assess readiness, or confirm that alarm, QR, NFC, scheduling, lock-screen, permission, service, or persistence changes are safe.
---

# UpLock Android QA

Use this workflow to turn a code change into reproducible evidence.

## 1. Load the project contract

From the repository root, read:

- `AGENTS.md`;
- `docs/TESTING.md`;
- `docs/ACCEPTANCE_TESTS.md` for device-sensitive behavior;
- relevant ADRs in `docs/decisions/`.

Identify which non-negotiable product invariants the change touches. Treat every alarm stop path, credential comparison, scheduler/receiver/service change, manifest change, permission, persisted key, and resource lifecycle as high risk.

## 2. Inspect before running

Review the diff and map changed behavior to evidence. Explicitly check:

- no unverified dismissal or snooze path was introduced;
- wrong QR/NFC credentials remain negative cases;
- neither the source nor dependency-merged manifest contains Internet/network-state permission, cleartext traffic, an unsafe exported component, or an unnecessary permission;
- schedule changes account for passed time, week wrap, timezone, reboot, package update, and exact-alarm permission;
- media, vibration, foreground service, camera, NFC, and wake resources are cleaned up;
- behavior changes have tests, changelog, and acceptance/documentation updates.

## 3. Run the mandatory gate

On Windows:

```powershell
powershell -ExecutionPolicy Bypass -File scripts/verify.ps1
```

On macOS/Linux/CI:

```bash
bash scripts/verify.sh
```

Do not regenerate `app/lint-baseline.xml` to hide a failure. Fix new issues. A baseline edit must be reviewed as debt movement.

When Android integration/UI code or `androidTest` changes and an emulator/device is available, also run:

```powershell
powershell -ExecutionPolicy Bypass -File scripts/verify-device.ps1
```

or `bash scripts/verify-device.sh`. This device gate runs `connectedDebugAndroidTest`. A host-only gate does not count as device evidence.

## 4. Add the right runtime evidence

The automated gate proves policy, JVM tests, Lint, compilation, and packaging only.

- Use an emulator for Compose/navigation and basic ringing smoke tests.
- Use a physical device for NFC, camera ergonomics, sound/vibration, lock-screen wake-up, exact-alarm delivery, reboot restore, overnight idle, battery restrictions, and OEM claims.
- Never say “real-device tested” unless a physical device, Android version, date, and named cases were actually recorded.

If hardware is unavailable, mark those cases `not yet verified`; do not infer success.

## 5. Report with evidence boundaries

Return a compact result with:

1. scope and high-risk invariants reviewed;
2. exact quality-gate command and pass/fail;
3. JVM and instrumented test counts/results, merged-manifest policy, and Lint baseline movement;
4. emulator device/API and flows, or `not run`;
5. physical device/API and checked acceptance cases, or `not run`;
6. APK path/hash when a build artifact is requested;
7. remaining risks and the next smallest safe action.

Do not convert a build result into an alarm-reliability claim.
