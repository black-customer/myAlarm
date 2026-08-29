# 0003 — Ringing exit guard uses a temporary application overlay

- Status: Accepted
- Date: 2026-08-28

## Context

While an alarm is ringing, Android still lets a person open Home or Recents. A normal activity cannot reliably cover Recents or bring itself back after it loses foreground focus. Accessibility services are reserved for general assistive tools, and device-owner lock task mode would require a dedicated managed phone. UpLock targets a normal sideloaded personal device.

## Decision

Declare `SYSTEM_ALERT_WINDOW` and ask the user to grant the corresponding special access before a newly configured alarm is enabled. The foreground ringing service may add one full-screen `TYPE_APPLICATION_OVERLAY` only after the ringing activity loses foreground focus or Android reports that the app task was removed. Internal permission flows suppress the request, and non-normal system audio modes suppress it to avoid covering calls.

The overlay exists only while the alarm is ringing, the device is unlocked, and special access remains granted. It offers no dismissal action: any tap or a two-second timer only reopens the non-exported challenge activity. The service remains the dismissal authority and still requires an exact persisted QR/NFC credential match. The overlay is removed when the challenge activity resumes, the screen turns off, verification succeeds, the service is destroyed, or eligibility is lost.

Do not add an accessibility service, usage access, device-owner mode, monitoring of other apps, or a persistent overlay. Existing enabled alarms remain enabled across upgrade even if the new special access has not yet been granted; the app reports that degraded state instead of silently changing persisted configuration.

## Consequences

- The user must explicitly grant a high-sensitivity Android special access.
- Home/Recents escape becomes harder on compatible devices without creating a new stop path.
- Critical system windows remain above application overlays, and Android or an OEM may still block the return launch or kill the process.
- Force-stop, power-off, uninstall, permission revocation, and every OEM task cleaner cannot be prevented and must remain documented limitations.

## Verification

JVM tests cover eligibility and idempotent guard sessions. Instrumented tests cover the declared permission, non-exported service, `stopWithTask=false`, permission UI states, and truthful fallback copy. Emulator and physical-device acceptance cover Home, Recents, task removal, two-second/tap return, lock screen, permission revocation, incoming calls, and OEM task cleaners without treating build success as reliability evidence.
