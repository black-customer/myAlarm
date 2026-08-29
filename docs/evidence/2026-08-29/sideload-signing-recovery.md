# Sideload signing recovery evidence — 2026-08-29

## Reported failure

Android rejected the 2026-08-28 APK as conflicting with the installed UpLock application. Both APKs used `com.uplock.alarm`, so replacement required the same signing certificate.

## Root cause

- The original tester line used a repository-local Android debug key with certificate SHA-256 `3C4DEEADC1A12FA36C605A6D9BC012BA82B11DE5AF83695C4925AC4A1A5CAB49`.
- The rejected APK used the host debug key with certificate SHA-256 `AE7B7492195124494ABD82F02083EC42729716F5318ED8D7C2D0E5DA93D5AF47`.
- The package name matched but the certificate did not, so Android correctly refused to treat it as an update. Equal package names cannot bypass signer identity.

## Recovery

- The original private key was still available and was copied to a fixed location outside the repository. The ignored local signing configuration now points to that stable copy.
- Both locally configured debug builds and the release alpha use the recovered certificate. `versionCode` increased from 1 to 2 and `versionName` is `0.2.0-alpha.1`.
- `scripts/build-alpha.ps1` and `scripts/build-alpha.sh` run the quality gate, require local signing configuration, assemble release, and fail closed unless `apksigner` reports the recorded recovered fingerprint.
- Keystores, passwords, and `keystore.properties` remain excluded from Git. `docs/SIGNING.md` defines backup and delivery rules; only the versioned `dist/` artifact is a tester deliverable.

## Automated and emulator evidence

- `powershell -ExecutionPolicy Bypass -File scripts/build-alpha.ps1` passed the repository policy checks, debug and release dependency-merged manifest policy, 21 JVM tests, Android Lint, debug assembly, R8 release assembly, and signer verification.
- Generated APK: `dist/UpLock-alpha-0.2.0-alpha.1.apk`, package `com.uplock.alarm`, version code 2, version name `0.2.0-alpha.1`.
- APK size: 2,496,328 bytes. APK SHA-256: `135A030CB5C61F5F872BA9379A841742F8967E346B5A41854F412F8F40E8AD9A`.
- APK signer SHA-256: `3C4DEEADC1A12FA36C605A6D9BC012BA82B11DE5AF83695C4925AC4A1A5CAB49`; APK Signature Scheme v2 verification passed.
- Android 16/API 36 emulator upgrade test:
  1. Installed version code 1 signed by the recovered certificate.
  2. Created a marker inside the package data directory.
  3. Ran `adb install -r` with the version-code-2 signed release; Package Installer returned `Success`.
  4. Confirmed the marker remained, the installed package reported version code 2/version name `0.2.0-alpha.1`, and `MainActivity` launched.

## Evidence boundary and user action

The exact installed certificate on the owner's physical phone has not been read through ADB, so physical-phone replacement is not yet claimed as passed. The recovered certificate matches the build path used for the earlier tester artifact and the emulator upgrade path is proven. The owner should first install the new versioned alpha over the existing app without uninstalling.

If Android still reports a conflict, do not uninstall immediately. Connect the phone through ADB or provide the exact old APK so its certificate can be compared. Without the private key matching an unknown installed certificate, Android offers no data-preserving sideload update path.
