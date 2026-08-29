# Product and engineering roadmap

The current target is a dependable sideloaded alpha. App-store work is deliberately deferred.

## Phase 0 — Functional MVP (implemented)

- One weekday-repeating exact alarm.
- Foreground ringing with lock-screen UI, sound, and vibration.
- QR and NFC binding with credential-gated dismissal.
- Restore after boot/time/timezone/package/permission events.
- Permission onboarding and one-time smoke test.
- Offline local persistence.

Exit evidence: build and initial emulator smoke exist. Full real-device acceptance remains open.

## Phase 1 — Safe iteration baseline (complete)

- Repository `AGENTS.md` and Definition of Done.
- Architecture, testing, development, ADR, changelog, contribution, and debt records.
- One-command local quality gate and GitHub CI.
- Lint baseline that rejects new warnings.
- Repository-level QA skill for repeatable coding-agent verification.
- Initial Git history baseline.

Exit criteria: the complete gate passes from a clean checkout and governance files are versioned.

## Phase 2 — Reliability alpha (current)

- Completed: split the oversized Compose application file by screen/responsibility.
- Completed: add the first instrumented suite for installed-manifest policy, navigation, NFC UI lifecycle, and Back/volume handling.
- Completed: require Activity + Service credential verification and add negative/one-time JVM tests.
- Completed: remove ML telemetry transport and enforce offline policy on the final merged manifest.
- Completed: make the scheduled alarm challenge page reachable through system notification and app-launch fallbacks; split preview from real delivery testing.
- Completed: restore edit-flow Back navigation and add NFC hardware onboarding.
- Completed in code: add a ringing-only Home/Recents exit guard with explicit overlay permission and notification fallback; physical-device acceptance remains open.
- Completed: establish stable sideload signing, versioned alpha packaging, signer verification, and upgrade documentation.
- Completed: add `AlarmConfigStore`, `AlarmScheduling`, and `AlarmRestoreCoordinator` boundaries without changing persistent keys or challenge credentials.
- Completed: add DataStore recreation/legacy corruption, restore action, Activity reconstruction, Service credential/resource lifecycle, stable-signer upgrade, and real AlarmManager → process-death → `START_STICKY` emulator probes.
- Completed: decide the alpha emergency-recovery boundary in ADR 0006; Android Force stop remains the disclosed last resort and no in-app bypass is added.
- Completed in code: set `0.2.0-alpha.2` / `versionCode 3` and make distribution fail closed on a checked physical-evidence record; the APK is not released yet.
- Complete Android 12+ physical-device acceptance for QR and NFC.
- Test reboot, timezone, overnight idle, battery saver, and exact-alarm permission transitions.
- Build an OEM matrix starting with the actual devices available to the project owner.
- Record the owner-controlled encrypted off-machine signing-key backup.

Exit criteria: all core acceptance cases pass on at least one physical Android 12+ device, wrong-credential dismissals remain zero, and the only delivered artifact is the evidence-gated signed alpha.2 APK.

## Phase 3 — Product alpha

- Multiple alarms and one-time alarms.
- Custom alarm sound, gradual volume, and vibration patterns.
- Local wake-up history and streaks.
- Accessibility, larger text, TalkBack, dark mode, and small-screen review.
- Performance and battery profiling.

Each item requires its own acceptance criteria and must not weaken Phase 2 reliability.

## Deferred until explicitly approved

- App-store signing, listing, policy, privacy page, and marketing assets.
- Accounts, cloud sync, telemetry, ads, or any network permission.
- Holiday/calendar integration.
- Companion hardware beyond passive QR/NFC tags.
