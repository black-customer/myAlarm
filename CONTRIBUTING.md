# Contributing to UpLock

UpLock is still an alpha, but every change must be safe to review, reproduce, and reverse. Start with `AGENTS.md`; it is the repository contract for both people and coding agents.

## Development flow

1. Create a short-lived branch from `main`.
2. Keep one behavioral purpose per change. Separate dependency upgrades and broad refactors from features.
3. Write or update tests before considering the implementation complete.
4. Run the full local quality gate.
5. Update user-facing documentation and `CHANGELOG.md` when behavior changes.
6. Open a pull request using the repository template and report the evidence you actually collected.

## Quality gate

From the repository root:

```powershell
powershell -ExecutionPolicy Bypass -File scripts/verify.ps1
```

On macOS/Linux or in CI:

```bash
bash scripts/verify.sh
```

The gate verifies repository policy, runs JVM tests, runs Android Lint with new warnings treated as errors, and assembles the debug APK.

## Sideload alpha package

Tester APKs must use the stable sideload certificate and an incremented version code. On Windows run:

```powershell
powershell -ExecutionPolicy Bypass -File scripts/build-alpha.ps1
```

On macOS/Linux run `bash scripts/build-alpha.sh`. Distribute only the versioned APK created under ignored `dist/`; never distribute `app-debug.apk`. See `docs/SIGNING.md`. Keystores and `keystore.properties` must remain outside Git and the private key requires encrypted backup.

## Commit and review rules

- Prefer `feat:`, `fix:`, `test:`, `docs:`, `refactor:`, and `chore:` prefixes.
- Never commit `local.properties`, credentials, keystores, build directories, IDE state, screenshots containing personal data, or copied QR/NFC credentials from a real user.
- Do not update `app/lint-baseline.xml` to hide a newly introduced warning. A baseline change must remove debt or explain every added entry.
- A reviewer should be able to connect each product requirement to code, automated evidence, or a named manual acceptance case.

## Pull request evidence

Report these independently:

- quality gate: pass/fail and command;
- emulator smoke test: device/API and flows tested;
- physical-device test: model/API and flows tested;
- not tested: any remaining alarm, lock-screen, NFC, reboot, or OEM behavior.

A successful build is not physical-device reliability evidence.
