# Testing strategy

## Principle

UpLock fails in the real world if it rings late, can be dismissed incorrectly, or consumes resources indefinitely. Tests therefore prioritize dismissal authorization, scheduling boundaries, process/system transitions, and resource cleanup over raw line coverage.

## Layers

### Local JVM tests — every change

Location: `app/src/test`.

Use for pure Kotlin behavior such as:

- next-trigger calculation across days and week wrap;
- configuration defaults and validation;
- credential comparison/format rules after those rules are extracted from Android UI;
- state reducers and repository serialization with test doubles.

These run in the mandatory quality gate.

### Instrumented and Compose tests — integration changes

Location: `app/src/androidTest`. Run with `scripts/verify-device.ps1` or `scripts/verify-device.sh` on a connected target.

Use for:

- onboarding and permission-state rendering;
- Home → task setup → saved state navigation;
- service/receiver intent wiring;
- process recreation and DataStore integration;
- wrong credential stays ringing; correct credential emits completion exactly once.

Instrumented tests complement but do not replace physical alarm tests.

### Emulator smoke — system integration

Record emulator model/API and test at least:

- first launch and home screen;
- saving time and challenge setup;
- “立即试响” opens the ringing UI, and the real test traverses AlarmManager → Receiver → Service;
- Back and volume do not dismiss;
- wrong QR does not dismiss and the bound QR does.

Screenshots may be stored under `docs/evidence/<date>/` when needed. Do not store real user credentials or personal notifications.

### Physical-device acceptance — reliability claims

Use `ACCEPTANCE_TESTS.md`. NFC, camera ergonomics, lock-screen wake-up, audio/vibration, boot restore, overnight battery behavior, and OEM policies require a real device. Report model, Android version, date, and exact checked cases.

## Required result language

Use precise statements:

- “quality gate passed” means policy + JVM tests + Lint + debug build;
- “emulator smoke passed” names the API and tested flows;
- “physical-device acceptance passed” names the device and completed checklist;
- anything else remains “not yet verified.”

Do not call a feature production-ready based only on compilation, screenshots, or an emulator.

## Regression priorities

1. Wrong QR/NFC can never dismiss.
2. Correct challenge dismisses once and schedules the next alarm.
3. Back/volume/notification UI cannot dismiss.
4. Passed times, week wrap, timezone, reboot, package update, and permission changes schedule correctly.
5. Media, vibration, camera, NFC, foreground service, and wake resources are released.
6. Persisted alarms survive process death and compatible upgrades.

## Current baseline

- Eighteen JVM tests cover core next-trigger behavior, production/test trigger isolation, runtime ringing state, exact credential authorization, one-time completion, and local ZXing QR decoding.
- Fourteen Android 16 emulator instrumented tests cover installed offline policy/component exposure, alarm-clock delivery and notification entry points, launcher routing, navigation, NFC UI lifecycle, and Back/volume handling.
- Alarm delivery integration tests cover isolated production/test PendingIntents, alarm notification entry points, AlarmManager test delivery, and launcher-to-challenge routing.
- Android Lint runs with new warnings as errors; historical warnings are explicit debt.
- The host gate checks the final dependency-merged manifest for Internet/network-state permissions.
- Emulator smoke evidence exists for onboarding/home/ringing; physical QR/NFC and alarm-delivery reliability remain separate.
- The complete Android 12+ physical-device acceptance checklist has not yet been recorded as passed.
