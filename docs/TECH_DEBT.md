# Technical debt register

Debt is recorded here so it is planned, reviewed, and removed deliberately. IDs are stable.

| ID | Priority | Debt | Risk | Exit condition |
| --- | --- | --- | --- | --- |
| TD-001 | P1 | `ui/MainApp.kt` owns several screens and is roughly 660 lines. | Feature edits create broad regression surfaces and merge conflicts. | Split by screen/responsibility with unchanged behavior and passing gate before the next major UI flow. |
| TD-002 | P1 | No `app/src/androidTest` suite. | Lifecycle, persistence, service intent, and Compose navigation regressions rely on manual discovery. | Add a small stable suite covering saved state and credential-gated completion. |
| TD-003 | P2 | Historical Android Lint warnings are baselined. | Old dependencies/SDK warnings and icon issues can mask aging infrastructure. | Resolve entries incrementally; baseline only shrinks. |
| TD-004 | P1 | Physical-device reliability matrix is incomplete. | OEM battery, lock-screen, NFC, and exact-alarm behavior may differ from emulator. | Record acceptance evidence on at least one Android 12+ device, then add available major OEMs. |
| TD-005 | P1 | Emergency recovery policy is not designed. | A lost/damaged task token can trap the user, while a weak escape becomes a sleepy bypass. | Approve a threat-modeled recovery UX and ADR before implementation. |

Priority meanings: P0 blocks use, P1 before reliability-alpha exit, P2 planned maintenance, P3 opportunistic.
