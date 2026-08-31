# Technical debt register

Debt is recorded here so it is planned, reviewed, and removed deliberately. IDs are stable.

| ID | Priority | Debt | Risk | Exit condition |
| --- | --- | --- | --- | --- |
| TD-003 | P2 | Historical Android Lint warnings are baselined. | Old dependencies/SDK warnings and icon issues can mask aging infrastructure. | Resolve entries incrementally; baseline only shrinks. |
| TD-004 | P1 | Physical-device reliability matrix is incomplete. | OEM battery, lock-screen, NFC, exact-alarm, overlay, and task-cleaner behavior may differ from emulator. | Record acceptance evidence on at least one Android 12+ device, including exit-guard behavior, then add available major OEMs. |
| TD-006 | P2 | Pinned AndroidX, CameraX, Compose, DataStore, and ZXing versions have newer stable releases. | Aging dependencies can miss fixes, while upgrading them inside feature work would mix risk and evidence. | Review Dependabot updates as a separate change and run the full host/device regression gate. |
| TD-007 | P1 | The recovered sideload signing key has a fixed local copy but an encrypted off-machine backup has not been recorded. | Loss of the only private key would force testers to uninstall and lose local alarms/credentials before installing future builds. | Record at least one encrypted backup and a recovery owner/location without committing the key or passwords. |
| TD-008 | P3 | No system dark theme: screens hardcode light surfaces (`Color.White`, `Mist`) with dark text. | Enabling `isSystemInDarkTheme` alone would break contrast on light-on-dark surfaces; the ringing screen already forces its own dark palette. | Add a reviewed dark `ColorScheme` plus per-screen surface tokens, and verify contrast on both themes before shipping it. |

Priority meanings: P0 blocks use, P1 before reliability-alpha exit, P2 planned maintenance, P3 opportunistic.

## Resolved

| ID | Resolved | Result |
| --- | --- | --- |
| TD-001 | 2026-08-23 | Split the 660-line `MainApp.kt` into entry, home, setup, challenge, and shared component files; largest UI file is now below 300 lines. |
| TD-002 | 2026-08-29 | Added injectable DataStore/token seams, Activity/DataStore recreation coverage, corrupt-field fallback, restore coordination tests, Service credential/resource lifecycle tests, and an emulator process-death/`START_STICKY` probe. |
| TD-005 | 2026-08-29 | ADR 0006 deliberately keeps Android Force stop as the alpha last resort and forbids an unreviewed in-app recovery bypass. |
