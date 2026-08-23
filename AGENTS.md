# UpLock repository instructions

These instructions apply to the entire repository. A deeper `AGENTS.md` may add narrower rules, but it must not weaken the product safety invariants below.

## Mission and current scope

UpLock（起身）is an offline-first native Android alarm. A ringing alarm is normally dismissed only after the configured physical challenge succeeds: scan the bound QR code or touch the bound NFC tag. The current goal is a reliable sideloaded alpha, not an app-store release.

## Non-negotiable product invariants

- Never add a normal stop, dismiss, or snooze path that bypasses successful challenge verification. Back, volume, notification actions, and ordinary screen controls must not stop the active alarm.
- A wrong QR code or NFC tag must never dismiss the alarm. Compare the stored random credential, not a human-readable label or location.
- Keep the app offline-first. Do not add `android.permission.INTERNET`, telemetry, remote configuration, ads, accounts, or cloud storage without an explicit product decision and a new ADR.
- Do not claim that Android can survive power-off, force-stop, uninstall, or every vendor battery restriction. UI and documentation must state platform limits honestly.
- Always release media, vibration, foreground-service, camera, NFC, and wake-related resources on the verified completion path and on lifecycle teardown.
- Keep Android components non-exported unless the platform must invoke them. Any exported component or new permission requires a security review and documentation update.
- Persisted preference keys and challenge credentials are user data contracts. Migrate them compatibly; do not silently reset alarms or credentials.

## Architecture boundaries

- `data/`: persistence models and repository; it is the source of truth for alarm configuration.
- `alarm/`: time calculation, exact scheduling, restore receivers, and the foreground ringing service.
- `challenge/`: QR generation/scanning and NFC NDEF handling.
- `ui/`: Compose screens and theme. Activity classes only bridge Android lifecycle/system APIs into UI state.
- UI must not write preferences or schedule alarms directly. Route those operations through the ViewModel/repository/scheduler boundary.
- Prefer unidirectional data flow: immutable UI state down, user events up. Keep Android-dependent code out of local unit-testable calculations.
- Before adding another responsibility to a file over roughly 400 lines, split it by screen or responsibility. Keep the current screen-level UI split intact instead of rebuilding a monolithic app file.

See `docs/ARCHITECTURE.md` and the ADRs in `docs/decisions/` before changing boundaries.

## Required workflow

1. Read the relevant code, tests, ADRs, and acceptance checks before editing.
2. Make the smallest coherent change; do not combine unrelated cleanup with feature work.
3. Add or update tests for scheduling, credential verification, persistence, or state transitions changed by the work.
4. Run the repository quality gate from the root:
   - Windows: `powershell -ExecutionPolicy Bypass -File scripts/verify.ps1`
   - macOS/Linux/CI: `bash scripts/verify.sh`
   - When Android integration/UI code or `androidTest` changes and a target is available, also run `scripts/verify-device.ps1` or `scripts/verify-device.sh`.
5. If behavior changes, update `CHANGELOG.md` and the relevant docs or `docs/ACCEPTANCE_TESTS.md` in the same change.
6. State exactly what was automated, emulator-tested, and real-device-tested. Never turn “build passed” into “alarm reliability verified.”

The gate runs repository policy checks, dependency-merged manifest policy checks, JVM tests, Android Lint, and a debug APK build. Existing Lint debt is recorded in `app/lint-baseline.xml`; new warnings fail the gate. Do not regenerate the baseline merely to make CI green. Fix new warnings, and only shrink the baseline when existing debt is resolved.

## Testing expectations

- Scheduling and pure Kotlin logic: local JVM unit tests in `app/src/test`.
- Android framework integration, Compose behavior, service/receiver wiring, QR camera flow, and lifecycle: instrumented tests in `app/src/androidTest` when feasible.
- Lock screen, exact alarm delivery, sound/vibration, NFC, boot restore, battery policy, and OEM behavior: emulator or real-device acceptance evidence is mandatory before claiming those behaviors are verified.
- A release candidate requires the checklist in `docs/ACCEPTANCE_TESTS.md` on at least one Android 12+ physical device. Cross-version/vendor coverage is tracked separately and must not be implied.

## Definition of done

A change is done only when:

- product invariants remain intact;
- the full quality gate passes;
- relevant automated tests were added or a concrete reason is documented;
- new permissions, dependencies, exported components, persistent keys, and architectural decisions are documented;
- user-visible behavior/copy and acceptance criteria are updated together;
- no secrets, local SDK paths, generated build directories, or personal data are committed;
- the handoff distinguishes build, automated test, emulator, and physical-device evidence.

## Review priorities

Review in this order:

1. Any path that can stop ringing without a matching challenge credential.
2. Missed or duplicate alarm scheduling across time, timezone, reboot, package update, and exact-alarm permission changes.
3. Foreground service, media, vibration, camera/NFC, lock-screen, and lifecycle cleanup.
4. Manifest exposure, permissions, cleartext/network access, logs, and credential leakage.
5. Persistence compatibility and recovery after process death.
6. Test coverage, accessibility, Chinese copy, and maintainability.

Do not approve blanket suppressions, disabled tests, relaxed Lint settings, or a larger Lint baseline unless the change contains a narrow written justification.

## Dependencies and decisions

- Use Kotlin, Jetpack Compose, AndroidX, and the existing Gradle structure unless an approved ADR changes them.
- Prefer platform/AndroidX capabilities over a new dependency. Pin dependency versions; never use dynamic versions.
- Add an ADR for a new network capability, storage model, architectural layer, background-execution strategy, or challenge/dismissal policy.
- Dependency upgrades are separate changes and must pass the full gate plus relevant smoke tests.

## Repository hygiene

- Use conventional commit intent (`feat:`, `fix:`, `test:`, `docs:`, `refactor:`, `chore:`) and keep commits reviewable.
- Preserve user changes in a dirty worktree. Do not rewrite or discard unrelated work.
- Treat `README.md` as the product entry point, `docs/ROADMAP.md` as the plan, `docs/TECH_DEBT.md` as the debt register, and `CHANGELOG.md` as the user-visible history.
- Use the repository skill `.agents/skills/uplock-android-qa` for verification and release-readiness work.
