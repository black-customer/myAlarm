# 0004 — Stable certificate for sideloaded alpha upgrades

- Status: Accepted
- Date: 2026-08-29

## Context

Android requires an update to retain the installed package name and signing certificate. Earlier tester builds relied on whichever debug keystore the build environment selected. Two environments selected different keys, so an otherwise valid APK could not update the installed app and Android reported a package conflict.

Uninstalling is not an acceptable normal upgrade path because UpLock stores alarm configuration and opaque QR/NFC credentials locally. The current product is a sideloaded alpha, so it needs a stable signing contract even though app-store release work remains deferred.

## Decision

Promote the recovered original tester certificate to the stable sideload alpha certificate. Keep its private key and passwords outside Git. Configure local builds through ignored `keystore.properties`, increment `versionCode` for every distributed APK, and distribute only the artifact produced by the checked-in alpha build script.

The alpha build script must run the repository quality gate, assemble the signed release variant, verify the certificate fingerprint, and copy a versioned APK into ignored `dist/`. Debug APKs are development artifacts and must not be handed to testers.

## Consequences

- Existing installations signed by the recovered original key can update without clearing local configuration.
- The signing key becomes critical project infrastructure and requires encrypted backup outside the repository.
- A build signed with any other key cannot update the same package. There is no safe code workaround for a lost or mismatched private key.
- App-store signing remains a separate future decision; changing keys later may require a controlled migration mechanism that ordinary sideload installs do not provide.

## Verification

The packaging scripts compare the generated APK certificate with the recorded SHA-256 fingerprint and fail closed on a mismatch. Upgrade acceptance installs a lower-version APK signed by the same recovered key, writes local state, applies the new APK with replacement enabled, and verifies that both package data and the new version remain present.
