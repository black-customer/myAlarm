## What changed

Describe the user-visible or engineering outcome and why it is needed.

## Risk review

- [ ] No challenge-dismissal bypass was introduced.
- [ ] Scheduling/time/timezone/reboot behavior was considered where relevant.
- [ ] Service, media, vibration, camera/NFC, and lifecycle cleanup was considered.
- [ ] Manifest permissions/exports and offline policy were considered.
- [ ] Persisted data remains compatible or includes a migration.

## Evidence

- [ ] `scripts/verify.ps1` or `scripts/verify.sh` passed.
- [ ] Tests were added/updated, or the reason is explained below.
- [ ] `CHANGELOG.md` and relevant docs/acceptance cases were updated.

Emulator (device/API and flows, or not run):

Physical device (model/API and cases, or not run):

Not yet verified:

## Dependency or policy changes

List new dependencies, permissions, exported components, persistent keys, Lint baseline changes, or ADRs. Write “none” when there are none.
