# Scheduled alarm entry fix evidence — 2026-08-24

## User-reported failure

A real alarm scheduled for 11:45 produced sound but did not open the QR challenge UI. The immediate preview did open it, leaving force-stop/task removal as the only discoverable escape. Back gesture from the first edit step also exited the app. NFC hardware requirements were not explained.

## Root cause

- Immediate preview explicitly started `AlarmRingingActivity`.
- Scheduled delivery only started the foreground service and relied on Android executing a full-screen notification intent.
- Android may show a heads-up notification instead of launching a full-screen intent while the device is in use, but the notification did not clearly expose its challenge-page action and launching UpLock did not route to the active alarm.
- `SetupFlow` did not register a Back handler for its internal step state.

## Remediation

- Production alarms now use `AlarmManager.setAlarmClock` with an explicit show intent.
- The service posts an ongoing high-priority alarm notification whose content, full-screen intent, and only action all open the challenge Activity.
- Process-local ringing state routes an already-visible or newly launched `MainActivity` to the challenge Activity; it cannot dismiss the service.
- App-level notification enablement and alarm-channel importance are part of readiness checks.
- Immediate preview and a separate one-minute AlarmManager test are now distinct UI actions and PendingIntents.
- Setup Back navigation and NFC tag purchase/write guidance were added.

## Automated and emulator evidence

- JVM tests: 18 passed, 0 failed, 0 skipped.
- Android 16 instrumented tests: 14 passed, 0 failed, 0 skipped on `xiahua_test` (`sdk_gphone64_x86_64`, API 36).
- Host quality gate passed with merged-manifest policy, JVM tests, Lint, and debug assembly. Lint reported no new findings; the one existing baseline item was unchanged.
- Debug APK: 34,741,287 bytes; SHA-256 `62CE49457571169CACA226E0D6DC6D40AD781E64D5C5F19DBEB0F875FF55F798`.
- A short-delay `setAlarmClock` integration test successfully traversed AlarmManager → Receiver → foreground Service and observed the active alarm notification on `xiahua_test` (API 36).
- The first full device run exposed two invalid raw-key Back test simulations; the tests were corrected to exercise `OnBackPressedDispatcher`, and the focused six-test UI suite then passed.
- Unlocked one-minute manual path: the launcher stayed foreground as Android allows, while an importance-high ongoing alarm notification with one “打开停止页” Activity action and a foreground ringing service appeared. Starting UpLock while it rang immediately resumed `AlarmRingingActivity` with the QR task visible.
- Locked one-minute manual path: the emulator moved from `Asleep` to `Awake`, resumed `AlarmRingingActivity`, and showed the QR task while retaining the ongoing alarm notification.
- `dumpsys alarm` showed the one-minute test and the production 07:30 alarm as separate `RTC_WAKEUP` alarm-clock records with different broadcast PendingIntents; the test did not replace production scheduling.

## Evidence boundary

No physical device was used. A real phone must still verify locked full-screen behavior, unlocked heads-up behavior, notification/channel revocation, OEM background policy, camera ergonomics, and physical NFC tags. This change must not be described as fully reliable until those cases pass on the reporting device.
