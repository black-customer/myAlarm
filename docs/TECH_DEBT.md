# Technical debt register

Debt is recorded here so it is planned, reviewed, and removed deliberately. IDs are stable.

| ID | Priority | Debt | Risk | Exit condition |
| --- | --- | --- | --- | --- |
| TD-002 | P1 | Alarm delivery and UI routing integration tests exist, but persistence/process-death and verified service-dismissal integration remain uncovered. | DataStore recovery or dismissal lifecycle regressions may still rely on manual discovery. | Add stable saved-state/process-recreation tests and a service dismissal integration harness. |
| TD-003 | P2 | Historical Android Lint warnings are baselined. | Old dependencies/SDK warnings and icon issues can mask aging infrastructure. | Resolve entries incrementally; baseline only shrinks. |
| TD-004 | P1 | Physical-device reliability matrix is incomplete. | OEM battery, lock-screen, NFC, exact-alarm, overlay, and task-cleaner behavior may differ from emulator. | Record acceptance evidence on at least one Android 12+ device, including exit-guard behavior, then add available major OEMs. |
| TD-005 | P1 | Emergency recovery policy is not designed. | A lost/damaged task token can trap the user, while a weak escape becomes a sleepy bypass. | Approve a threat-modeled recovery UX and ADR before implementation. |
| TD-006 | P2 | Pinned AndroidX, CameraX, Compose, DataStore, and ZXing versions have newer stable releases. | Aging dependencies can miss fixes, while upgrading them inside feature work would mix risk and evidence. | Review Dependabot updates as a separate change and run the full host/device regression gate. |
| TD-007 | P1 | The recovered sideload signing key has a fixed local copy but an encrypted off-machine backup has not been recorded. | Loss of the only private key would force testers to uninstall and lose local alarms/credentials before installing future builds. | Record at least one encrypted backup and a recovery owner/location without committing the key or passwords. |

Priority meanings: P0 blocks use, P1 before reliability-alpha exit, P2 planned maintenance, P3 opportunistic.

## Resolved

| ID | Resolved | Result |
| --- | --- | --- |
| TD-001 | 2026-08-23 | Split the 660-line `MainApp.kt` into entry, home, setup, challenge, and shared component files; largest UI file is now below 300 lines. |
