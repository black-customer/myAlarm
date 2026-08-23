# Reliability alpha evidence — 2026-08-23

## Environment

- Host: Windows, JDK 17, Gradle 8.14.3
- Emulator: `xiahua_test`, Android API 36 / Android 16, `sdk_gphone64_x86_64`
- Physical device: not used

## Host gate

Command: `scripts/verify.ps1` with the exact cached Gradle 8.14.3 executable override.

Covered repository policy, dependency-merged manifest policy, JVM tests, Android Lint, and debug APK assembly.

- 15 JVM tests passed, 0 failed, 0 skipped.
- Android Lint passed with no new findings; the one checked-in `OldTargetApi` baseline item remains.
- Debug APK: 34,741,287 bytes; SHA-256 `D4C69DE92BACEDBE55C38FDA55093376CC11600A9029F9365B26F8199C6EF1E5`.

## Device gate discovery

The first `connectedDebugAndroidTest` run executed six tests and failed one installed-manifest assertion. Although the source manifest did not request Internet access, the final APK contained `INTERNET` and `ACCESS_NETWORK_STATE`. Manifest-merger evidence traced both to `com.google.android.datatransport:transport-backend-cct`, pulled transitively by ML Kit.

Google's ML Kit disclosure documentation states that its Android SDKs collect diagnostics and usage analytics. That behavior conflicted with UpLock ADR 0001 even though barcode inference itself was on-device: <https://developers.google.com/ml-kit/android-data-disclosure>.

## Remediation

- Removed `com.google.mlkit:barcode-scanning` and its analytics transport graph.
- Kept CameraX and implemented QR frame decoding with the already bundled ZXing core library.
- Added `verifyMergedManifestPolicy`, which checks the final merged debug manifest for Internet/network-state permissions and cleartext traffic.
- Kept the installed-package assertion in `AppManifestPolicyTest` so dependency regressions fail on a device as well.

## Device gate result after remediation

- 6 tests passed, 0 failed, 0 skipped on Android 16 emulator.
- Verified by automation: final installed package has no Internet/network-state permission; ringing activity/service are non-exported; configured home opens editor; first setup renders; NFC UI enables listening; Back and volume do not finish the ringing activity.
- Manual post-install smoke confirmed that `MainActivity` remained resumed and rendered “第一次设置 1 / 3” with time and weekday controls.

## Evidence boundary

This does not verify physical camera QR recognition, NFC tag interaction, audible/vibration behavior, exact delivery, reboot restore, overnight idle, or OEM battery policy. Those remain physical-device acceptance items.
