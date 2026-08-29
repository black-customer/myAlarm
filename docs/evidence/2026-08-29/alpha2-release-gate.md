# 0.2.0-alpha.2 release gate

This is the fail-closed release record consumed by the alpha packaging scripts. Change a result to `PASS` only after attaching the named evidence from that exact run. Until every mandatory line passes, no `UpLock-alpha-0.2.0-alpha.2.apk` may be created under `dist/`.

Release gate: BLOCKED
Version code: 3
Signer SHA-256: 3C:4D:EE:AD:C1:A1:2F:A3:6C:60:5A:6D:9B:C0:12:BA:82:B1:1D:E5:AF:83:69:5C:49:25:AC:4A:1A:5C:AB:49
Host quality gate: PASS
Device test gate: PASS
Android 16 emulator regression: PASS
Android 12+ physical QR core: NOT RUN
In-place upgrade retention: NOT RUN
Invalid credential dismissals: 0
NFC acceptance: NOT COMPLETED
Physical device: NOT RUN
Android version: NOT RUN

## Required attachments and notes

- Commit tested: `8fb84b1`
- APK SHA-256:
- Upgrade source version and APK SHA-256:
- ADB `install -r` result and retained configuration evidence:
- Android 16 emulator name/API and test report: `xiahua_test`, `sdk_gphone64_x86_64`, API 36; 23/23 connected tests passed. See `reliability-alpha2-automation.md`.
- Physical-device brand/model/build:
- Bright-screen, lock-screen, background, pre-trigger task swipe, and reboot/timezone/battery results:
- Wrong ordinary QR, wrong UpLock QR, wrong NFC, correct QR, and correct NFC results:
- Home, Recents, task swipe, one-key cleanup, notification, launcher, key, call, power-menu, lock-screen, and overlay-revocation results:
- Overnight alarm evidence:
- Known OEM limitations:
