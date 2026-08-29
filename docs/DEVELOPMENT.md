# Development guide

## Prerequisites

- JDK 17
- Android SDK Platform 35
- Android SDK Build Tools 35.0.0
- Android Studio with an Android 12+ emulator for smoke testing
- Internet access for the first Gradle/dependency download

Use the checked-in Gradle Wrapper. Do not replace it with an unrecorded machine-specific Gradle installation in project scripts or CI.

## First build

On Windows:

```powershell
.\gradlew.bat assembleDebug
```

On macOS/Linux:

```bash
./gradlew assembleDebug
```

The debug APK is created at `app/build/outputs/apk/debug/app-debug.apk`. It is for local development only and must not be distributed to testers.

For a versioned, stable-signature sideload package, configure ignored `keystore.properties` from the example and run `scripts/build-alpha.ps1` or `scripts/build-alpha.sh` with a completed physical evidence record. The verified delivery APK is created under ignored `dist/`; see `docs/SIGNING.md`. A blocked or missing evidence record must stop packaging before an alpha.2 artifact is created.

## Required verification

Run the single project gate rather than choosing only the fastest task:

```powershell
powershell -ExecutionPolicy Bypass -File scripts/verify.ps1
```

```bash
bash scripts/verify.sh
```

It executes:

- `verifyProjectGuardrails`: required governance files and offline manifest policy;
- `verifyMergedManifestPolicy`: final dependency-merged manifest policy, including hidden network permissions;
- `testDebugUnitTest`: local JVM tests;
- `lintDebug`: Android structural/security/accessibility checks;
- `assembleDebug`: compile and package the local development APK.

With an emulator or device connected, run the separate device gate:

```powershell
powershell -ExecutionPolicy Bypass -File scripts/verify-device.ps1
```

It runs `connectedDebugAndroidTest`. This is intentionally separate from the host-only gate so a missing device cannot be mistaken for a passing device test.

For the destructive emulator-only stable-signer data-retention probe:

```powershell
powershell -ExecutionPolicy Bypass -File scripts/verify-upgrade-emulator.ps1 -DeviceSerial emulator-5554
```

For an emulator-only process-death/`START_STICKY` probe:

```powershell
powershell -ExecutionPolicy Bypass -File scripts/verify-process-restart-emulator.ps1 -DeviceSerial emulator-5554
```

Both scripts refuse physical devices. Updating the owner's real installation is a separate, non-destructive manual acceptance case and must start with `adb install -r`, never an uninstall.

Android Lint uses `app/lint-baseline.xml` for known debt and treats every new warning as an error. Fix new warnings. Do not regenerate the baseline just to pass the build.

## Change matrix

| Change | Minimum additional evidence |
| --- | --- |
| Pure time/config calculation | Focused JVM unit tests |
| Compose screen or navigation | Compose/instrumented test when feasible; emulator smoke |
| Scheduler, receiver, service, manifest, permission | Emulator smoke plus named manual cases |
| QR camera or NFC | Physical-device test for the affected challenge |
| Lock screen, audio, vibration, boot restore, OEM battery handling | Physical-device acceptance evidence |
| Persisted keys or credential format | Migration/default tests and recovery test |
| Dependency/SDK upgrade | Full gate plus emulator smoke; shrink/fix Lint debt where possible |

## Dependency policy

Use stable, pinned versions. Prefer Android platform or AndroidX APIs. A new dependency needs a short explanation in the pull request: capability, why existing code cannot provide it, maintenance/security impact, and license. Architectural dependencies require an ADR.

## Troubleshooting

- Wrapper download failures are infrastructure/network failures, not code failures. Record them separately and retry when the official Gradle distribution is reachable.
- In a constrained environment that already has the exact wrapper version cached, Windows verification may use `scripts/verify.ps1 -GradleExecutable <path-to-gradle.bat>`. Record that override; normal development and CI must use the wrapper.
- Exact alarm, notification, camera, NFC, and full-screen intent behavior depends on OS permissions. Follow the in-app permission checklist before diagnosing scheduling code.
- Never commit `local.properties`; Android Studio creates it with a machine-specific SDK path.
