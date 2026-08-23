# Changelog

All notable user-visible changes are recorded here. This project follows the spirit of Keep a Changelog while it is pre-release.

## [Unreleased]

### Added

- Project-level engineering guardrails: repository instructions, architecture and testing docs, ADRs, local verification scripts, CI, pull-request checks, and a repository QA skill.
- A locked Android Lint baseline so new warnings fail verification.
- Additional scheduling edge-case unit tests.

## [0.1.0] - 2026-08-23

### Added

- One repeating exact alarm with weekday selection.
- Lock-screen ringing through a foreground service with sound and vibration.
- QR credential binding, sharing, scanning, and challenge-gated dismissal.
- NFC NDEF credential binding and challenge-gated dismissal.
- Restore scheduling after boot, time/timezone changes, package replacement, and exact-alarm permission changes.
- Permission onboarding and a one-time alarm smoke-test path.
- Offline-only local persistence and initial JVM scheduling tests.
