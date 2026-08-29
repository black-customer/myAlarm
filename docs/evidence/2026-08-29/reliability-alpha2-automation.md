# Reliability alpha.2 automated evidence

- Date: 2026-08-29
- Commit tested: `8fb84b1`
- Candidate source identity: `0.2.0-alpha.2` (`versionCode 3`)
- Stable signer SHA-256: `3C:4D:EE:AD:C1:A1:2F:A3:6C:60:5A:6D:9B:C0:12:BA:82:B1:1D:E5:AF:83:69:5C:49:25:AC:4A:1A:5C:AB:49`
- Android target: `xiahua_test` AVD / `sdk_gphone64_x86_64`, Android 16, API 36, x86_64
- Physical device: not connected; no physical claims are made

## Host gate

Command:

```powershell
powershell -ExecutionPolicy Bypass -File scripts/verify.ps1
```

Result: PASS. Repository guardrails, dependency-merged offline manifest policy, 25 JVM tests, Android Lint, and the version-code-3 debug build passed. The checked Lint baseline did not change.

The JVM additions cover:

- production delivery reschedules the next enabled occurrence while a test delivery does not;
- boot, time, timezone, package replacement, and exact-alarm-permission restore actions schedule only enabled configuration;
- ringing resource state is active during the Service lifecycle and reports fully released after cleanup.

## Android 16 device gate

Command:

```powershell
powershell -ExecutionPolicy Bypass -File scripts/verify-device.ps1
```

Result: PASS, 23 tests, 0 failed, 0 skipped. The upgrade fixture tests are deliberately filtered from the normal device suite and run only through the guarded emulator upgrade script.

New integration evidence includes:

- DataStore/repository recreation preserves time, weekdays, enabled state, task type, and the exact challenge credential;
- malformed/out-of-range non-sensitive values safely fall back, a valid legacy credential remains unchanged, and the alarm does not become enabled;
- blank and wrong Service credentials leave ringing state, ongoing notification, sound, vibration, and wake lock active;
- the exact persisted credential dismisses once and releases sound, vibration, wake lock, ongoing notification, and an active exit-guard overlay;
- repeated application launch while the real ringing Service is active returns to `AlarmRingingActivity` after Activity/task reconstruction.

## Stable-signer upgrade probe

Command:

```powershell
powershell -ExecutionPolicy Bypass -File scripts/verify-upgrade-emulator.ps1 -DeviceSerial emulator-5554
```

Result: PASS. The script first proved `ro.kernel.qemu=1`, then installed a stable-signed internal version-code-2 fixture, persisted all alarm fields plus the exact NFC credential, applied the stable-signed version-code-3 fixture with `adb install -r`, and verified every field and the package version afterward.

- Version-code-2 fixture: 12,651,271 bytes; SHA-256 `50F161656B036B434B8A61D1F6E129C0451444C50F9188F35E6F1FEF52CBC1E0`
- Version-code-3 fixture: 12,651,271 bytes; SHA-256 `62D566C004CC8B5C8F751B72ED1484F80E753E2B0606EEA7B996205F00B2FA81`

These are internal debug fixtures under `app/build/`, not tester artifacts. The script rejects physical devices. Actual alpha.1 → alpha.2 retention on the owner's phone remains mandatory.

## Process-death recovery probe

Command:

```powershell
powershell -ExecutionPolicy Bypass -File scripts/verify-process-restart-emulator.ps1 -DeviceSerial emulator-5554
```

Result: PASS. The guarded test scheduled the normal AlarmManager test PendingIntent. After `AlarmReceiver` established an `isForeground=true` `AlarmRingingService`, the script terminated the debuggable app process with `run-as ... kill -9`. Android restarted the `START_STICKY` Service under a different PID; opening `MainActivity` then made `AlarmRingingActivity` the top resumed Activity. The script used Android Force stop only for emulator cleanup after collecting the result.

## Release evidence gate

`scripts/assert-alpha2-evidence.ps1` correctly rejected the checked `BLOCKED` record. `dist/UpLock-alpha-0.2.0-alpha.2.apk` does not exist. The alpha packaging script now requires that record, reruns host/device gates, verifies release metadata and signer, and only then copies the single allowed artifact name.

## Not run / still blocking

- Android 12+ physical QR acceptance, including wrong/ordinary/correct codes.
- Real NFC NTAG213/215/216 write, wrong-tag rejection, and correct-tag dismissal.
- Owner-phone non-destructive alpha.1 → alpha.2 update and installed-certificate capture.
- Physical lock-screen/audio/vibration, pre-trigger task removal, Home/Recents/one-key cleanup, incoming call, power menu, permission revocation, reboot, timezone, battery saver, and overnight delivery.
- Encrypted off-machine backup of the stable signing private key.
- Bash script execution; Bash is not installed on this Windows host. Windows equivalents passed, and shell files remain subject to CI/macOS/Linux execution.
