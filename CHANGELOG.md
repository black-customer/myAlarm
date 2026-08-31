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
- A ringing-only exit guard that uses explicitly granted overlay access to return from Home/Recents to the QR/NFC task after a tap or two seconds, with system-visible feedback where Recents renders above ordinary app overlays.
- Internal configuration, scheduling, and restore contracts that make alarm state transitions testable without changing the saved schema or dismissal authority.
- DataStore recreation/corruption, system restore, Service resource lifecycle, Activity reconstruction, and stable-signer upgrade regression probes.
- A fail-closed `0.2.0-alpha.2` evidence gate that refuses to create the distribution APK until host, device, Android 16 emulator, physical QR, upgrade-retention, and invalid-credential evidence is recorded.

### Changed

- Split the 660-line Compose application file into screen/responsibility files without changing the intended flow.
- Require the ringing Activity and foreground Service to independently verify the stored challenge credential before dismissal.
- Replace ML Kit barcode scanning with local ZXing frame decoding.
- Schedule user alarms with `AlarmManager.setAlarmClock` and distinguish immediate preview from real delivery testing.
- Treat disabled app notifications or a low-importance alarm channel as a blocking readiness problem.
- Require exit-guard special access before newly enabling an alarm or running the one-minute real test, while preserving already-enabled alarms during upgrade.
- Keep the quality gate reproducible by tracking dependency freshness through pinned Dependabot changes instead of Lint's time-dependent latest-version check.
- Set the next source identity to `0.2.0-alpha.2` (`versionCode 3`) while keeping its distribution artifact blocked until physical acceptance passes.

### Fixed

- Restored the original tester signing certificate, incremented the sideload version to `0.2.0-alpha.1` (`versionCode 2`), and added a fail-closed alpha packaging workflow so future APKs can replace existing installations without changing signer.
- Removed transitive analytics transport that silently added Internet and network-state permissions to the final APK.
- Extended the quality gate to inspect the dependency-merged manifest, not only the source manifest.
- Made an active alarm reachable through full-screen notification, a visible “打开停止页” notification action, and automatic redirect when the app is opened while ringing.
- System Back/gesture navigation now moves to the previous setup step or returns from alarm editing to Home instead of exiting the app.
- Malformed or out-of-range non-sensitive saved fields now fall back safely without enabling the alarm or replacing a valid QR/NFC credential.

### Fixed

- Toggling an alarm now reads the latest saved configuration before scheduling, instead of a possibly-stale UI snapshot that could schedule the wrong time.
- Enabling an alarm no longer silently loses the schedule when the exact-alarm permission is missing; the permission is checked before the previous alarm is cancelled.
- Challenge verification reads the stored credential directly, so a valid QR/NFC scan is no longer rejected when the first configuration snapshot has not loaded yet.
- Alarm sound now prepares asynchronously and falls back to the next available ringtone on failure, instead of ringing silently (vibration only).
- The QR scanner no longer risks keeping the camera bound after the screen is closed, and avoids allocating a luminance buffer per frame.
- Interrupting an NFC write (leaving the screen) now reports the interruption instead of leaving the write pending.
- The NFC write button is disabled while waiting for a tag, preventing duplicate write attempts.
- A successful QR/NFC match on the ringing screen clears the previous error text instead of showing both.

### Changed

- The ringing-screen clock and Home countdown now refresh every minute instead of staying frozen until something else redraws.
- The ringing screen shows a visible message when a touched NFC tag does not match the bound credential.
- Unified design tokens for corner radii, button heights, and accent color; rounded dark ringing panel color into the palette.
- Accessibility and touch polish: switch and challenge icons have content descriptions, weekday selection exposes selected state, readiness actions and location chips meet minimum touch targets, and the ringing-screen bottom hint is larger and more readable.

## [0.1.0] - 2026-08-23

### Added

- One repeating exact alarm with weekday selection.
- Lock-screen ringing through a foreground service with sound and vibration.
- QR credential binding, sharing, scanning, and challenge-gated dismissal.
- NFC NDEF credential binding and challenge-gated dismissal.
- Restore scheduling after boot, time/timezone changes, package replacement, and exact-alarm permission changes.
- Permission onboarding and a one-time alarm smoke-test path.
- Offline-only local persistence and initial JVM scheduling tests.
