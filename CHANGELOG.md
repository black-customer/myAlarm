# Changelog

All notable user-visible changes are recorded here. This project follows the spirit of Keep a Changelog while it is pre-release.

## [Unreleased]

### Added

- Project-level engineering guardrails: repository instructions, architecture and testing docs, ADRs, local verification scripts, CI, pull-request checks, and a repository QA skill.
- A locked Android Lint baseline so new warnings fail verification.
- Additional scheduling edge-case unit tests.
- A separate emulator/device gate with Compose, activity-key handling, and installed-manifest policy tests.
- Pure JVM tests for exact challenge authorization, one-time completion, and local QR decoding.
- A separate one-minute real alarm test that uses the same AlarmManager → Receiver → Service path as a scheduled alarm.
- In-app NFC hardware guidance for writable NDEF NTAG213/215/216 tags.

### Changed

- Split the 660-line Compose application file into screen/responsibility files without changing the intended flow.
- Require the ringing Activity and foreground Service to independently verify the stored challenge credential before dismissal.
- Replace ML Kit barcode scanning with local ZXing frame decoding.
- Schedule user alarms with `AlarmManager.setAlarmClock` and distinguish immediate preview from real delivery testing.
- Treat disabled app notifications or a low-importance alarm channel as a blocking readiness problem.

### Fixed

- Removed transitive analytics transport that silently added Internet and network-state permissions to the final APK.
- Extended the quality gate to inspect the dependency-merged manifest, not only the source manifest.
- Made an active alarm reachable through full-screen notification, a visible “打开停止页” notification action, and automatic redirect when the app is opened while ringing.
- System Back/gesture navigation now moves to the previous setup step or returns from alarm editing to Home instead of exiting the app.

## [0.1.0] - 2026-08-23

### Added

- One repeating exact alarm with weekday selection.
- Lock-screen ringing through a foreground service with sound and vibration.
- QR credential binding, sharing, scanning, and challenge-gated dismissal.
- NFC NDEF credential binding and challenge-gated dismissal.
- Restore scheduling after boot, time/timezone changes, package replacement, and exact-alarm permission changes.
- Permission onboarding and a one-time alarm smoke-test path.
- Offline-only local persistence and initial JVM scheduling tests.
