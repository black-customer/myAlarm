# Sideload signing and upgrades

Android identifies an update by both `applicationId` and signing certificate. UpLock uses `com.uplock.alarm`; an APK with that package name can replace an installed copy only when its signing certificate matches and its `versionCode` is not lower.

## Stable alpha certificate

All APKs given to testers must be produced by `scripts/build-alpha.ps1` or `scripts/build-alpha.sh`. The alpha.2 scripts first validate a checked physical-device evidence record under `docs/evidence/`, then run the host and connected-device gates, check the dependency-merged release manifest and release identity, build the signed release variant, and reject any APK whose signer is not:

`SHA-256 3C:4D:EE:AD:C1:A1:2F:A3:6C:60:5A:6D:9B:C0:12:BA:82:B1:1D:E5:AF:83:69:5C:49:25:AC:4A:1A:5C:AB:49`

The private key and `keystore.properties` must remain outside Git. Copy `keystore.properties.example` for local setup. Back up the private key in at least one encrypted location; losing it permanently removes the ability to update existing installations without uninstalling and losing local app data.

Do not distribute `app-debug.apk`. Its signer depends on local build configuration and it is not the project delivery artifact. Distribute only the versioned APK under `dist/` created by the alpha build script.

For alpha.2, pass the completed evidence record explicitly:

```powershell
powershell -ExecutionPolicy Bypass -File scripts/build-alpha.ps1 `
  -PhysicalEvidencePath docs/evidence/<date>/alpha2-release-gate.md
```

```bash
bash scripts/build-alpha.sh docs/evidence/<date>/alpha2-release-gate.md
```

The checked template remains `BLOCKED`; editing source version fields or running `assembleRelease` does not authorize distribution. The only alpha.2 handoff name is `dist/UpLock-alpha-0.2.0-alpha.2.apk`.

## 2026-08-29 recovery

The first tester build was signed with the repository-local Android debug key above. A later build used the host debug key with fingerprint `AE:7B:74:92:19:51:24:49:4A:BD:82:F0:20:83:EC:42:72:97:16:F5:31:8E:D8:D7:C2:D0:E5:DA:93:D5:AF:47`. Android correctly rejected that APK as a conflicting application.

The original private key was recovered and promoted to the stable sideload alpha key. Version `0.2.0-alpha.1` uses `versionCode 2` and the original certificate, so it is expected to update the tester build without uninstalling or clearing configuration.

If Android still reports a conflict, stop instead of uninstalling immediately. Capture the installed package certificate through ADB or provide the exact previously installed APK for comparison. An APK signed by an unknown certificate cannot be converted into a compatible update without its original private key.
