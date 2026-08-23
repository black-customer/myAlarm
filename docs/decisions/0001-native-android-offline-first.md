# 0001 — Native Android and offline-first architecture

- Status: Accepted
- Date: 2026-08-23

## Context

Reliable alarms require Android-specific APIs including exact alarms, foreground services, full-screen intents, lock-screen behavior, camera, and NFC. The initial product does not need accounts, remote data, analytics, or cloud coordination. Network access would add privacy, security, failure, and policy surface without helping the core wake-up flow.

## Decision

Build UpLock as a native Kotlin/Jetpack Compose Android application with a minimum SDK of 26. Store configuration and opaque challenge credentials locally. QR recognition must use a local decoder without analytics transport. Do not request `android.permission.INTERNET`/`ACCESS_NETWORK_STATE` or add telemetry/cloud services unless a later explicit product decision supersedes this ADR.

## Consequences

- Android system behavior can be integrated directly and tested at the relevant lifecycle boundaries.
- The app works without connectivity and does not upload camera frames, alarms, or credentials.
- Cross-platform support is not provided by this codebase.
- New network features require a privacy/security review, user-visible rationale, manifest change, and superseding ADR.

## Verification

`verifyProjectGuardrails` checks source policy, and `verifyMergedManifestPolicy` checks the final dependency-merged manifest for Internet/network-state permissions and cleartext traffic. Device testing verifies that QR and NFC flows remain functional offline.
