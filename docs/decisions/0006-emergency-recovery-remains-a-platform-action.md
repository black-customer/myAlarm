# 0006 — Reliability alpha emergency recovery remains a platform action

- Status: Accepted
- Date: 2026-08-29

## Context

UpLock intentionally makes half-awake dismissal difficult. An in-app PIN, hidden stop button, countdown escape, or weak recovery phrase could become the easiest routine dismissal path and defeat the product. Conversely, a lost or damaged QR/NFC challenge can leave the user without the normal completion path. Android always retains system-level controls such as Force stop, power-off, and uninstall, and an ordinary app cannot reliably block them.

## Decision

For `0.2.0-alpha.2`, do not add an in-app emergency stop, snooze, password, or recovery bypass. The documented last-resort recovery is Android system Settings → Apps → UpLock → Force stop. This is deliberately outside the ordinary ringing UI, requires an intentional system-level sequence, and remains controlled by Android.

The UI and documentation must continue to state that Force stop, power-off, and uninstall can interrupt the alarm. A future in-app recovery flow requires a separate ADR with an explicit threat model, delay and friction analysis, accessibility review, lost-token recovery plan, and tests proving it does not become a sleepy bypass.

## Consequences

- The normal challenge-only dismissal invariant remains unchanged.
- A user who loses the bound task credential must use Android system controls and then rebind the challenge before relying on the next alarm.
- The app cannot claim to be impossible to stop or resistant to all OEM cleanup behavior.
- A friendlier controlled recovery remains future product work, not an unreviewed reliability-alpha feature.

## Verification

Code review and automated tests confirm that Activity, notification, Back/volume handling, and exit-guard UI do not stop the Service. The physical acceptance checklist verifies wrong QR/NFC rejection and records Force stop only as a disclosed last resort, never as normal dismissal.
