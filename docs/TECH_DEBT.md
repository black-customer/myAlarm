# Technical debt register

Debt is recorded here so it is planned, reviewed, and removed deliberately. IDs are stable.

| ID | Priority | Debt | Risk | Exit condition |
| --- | --- | --- | --- | --- |
| TD-002 | P1 | Alarm delivery and UI routing integration tests exist, but persistence/process-death and verified service-dismissal integration remain uncovered. | DataStore recovery or dismissal lifecycle regressions may still rely on manual discovery. | Add stable saved-state/process-recreation tests and a service dismissal integration harness. |
| TD-003 | P2 | Historical Android Lint warnings are baselined. | Old dependencies/SDK warnings and icon issues can mask aging infrastructure. | Resolve entries incrementally; baseline only shrinks. |
| TD-004 | P1 | Physical-device reliability matrix is incomplete. | OEM battery, lock-screen, NFC, and exact-alarm behavior may differ from emulator. | Record acceptance evidence on at least one Android 12+ device, then add available major OEMs. |
| TD-005 | P1 | Emergency recovery policy is not designed. | A lost/damaged task token can trap the user, while a weak escape becomes a sleepy bypass. | Approve a threat-modeled recovery UX and ADR before implementation. |

Priority meanings: P0 blocks use, P1 before reliability-alpha exit, P2 planned maintenance, P3 opportunistic.

## Resolved

| ID | Resolved | Result |
| --- | --- | --- |
| TD-001 | 2026-08-23 | Split the 660-line `MainApp.kt` into entry, home, setup, challenge, and shared component files; largest UI file is now below 300 lines. |
