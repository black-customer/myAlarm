# 0002 — Challenge-gated alarm dismissal

- Status: Accepted
- Date: 2026-08-23

## Context

The product exists because a conventional one-tap stop or hardware-button interaction is too easy to perform while half asleep. A dismissal escape hidden in a notification, Back action, volume action, or ordinary UI would invalidate the core behavior. At the same time, Android cannot prevent power-off, force-stop, or uninstall.

## Decision

During normal operation, the active alarm may stop only after the configured QR or NFC payload exactly matches the locally stored opaque credential. Wrong or malformed payloads keep ringing. Back, volume, and notification actions do not dismiss or snooze. Platform limitations are disclosed rather than misrepresented.

Any future emergency recovery must be explicitly designed, threat-modeled for sleepy bypass, and accepted in a new ADR before implementation.

## Consequences

- Dismissal authorization is a safety-critical boundary and receives the highest review priority.
- Camera/NFC permission failures need recovery guidance without adding an immediate stop action.
- A lost task token currently creates operational risk, tracked as TD-005.
- Automated tests must cover negative credentials as well as success; real-device tests cover physical QR/NFC behavior.

## Verification

Code review traces every service stop path. Tests assert that invalid credentials cannot emit completion and that valid completion occurs once. The manual checklist verifies Back, volume, wrong QR/NFC, and correct challenge behavior on a physical device.
