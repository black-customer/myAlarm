#!/usr/bin/env bash
set -euo pipefail

project_root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
candidate_apk="$project_root/app/build/outputs/apk/acceptance/app-acceptance.apk"
candidate_metadata="$project_root/app/build/outputs/apk/acceptance/output-metadata.json"
expected_signer="3c4deeadc1a12fa36c605a6d9bc012ba82b11de5af83695c4925ac4a1a5cab49"
sdk_root="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}"

if [[ -z "$sdk_root" ]]; then
  echo "ANDROID_SDK_ROOT or ANDROID_HOME must point to the Android SDK." >&2
  exit 1
fi
apk_signer="$sdk_root/build-tools/35.0.0/apksigner"
if [[ ! -x "$apk_signer" ]]; then
  echo "Pinned apksigner was not found at $apk_signer" >&2
  exit 1
fi

cd "$project_root"
bash scripts/verify.sh
bash scripts/verify-device.sh
./gradlew --no-daemon --stacktrace \
  verifyAlphaSigningConfiguration verifyAcceptanceMergedManifestPolicy assembleAcceptance

if [[ ! -f "$candidate_metadata" ]] ||
  ! grep -Eq '"versionCode"[[:space:]]*:[[:space:]]*3([,[:space:]]|$)' "$candidate_metadata" ||
  ! grep -Eq '"versionName"[[:space:]]*:[[:space:]]*"0\.2\.0-alpha\.2-acceptance"' "$candidate_metadata"; then
  echo "Unexpected acceptance candidate identity." >&2
  exit 1
fi

signer_output="$($apk_signer verify --print-certs "$candidate_apk")"
normalized_signer_output="$(printf '%s' "$signer_output" | tr '[:upper:]' '[:lower:]' | tr -d ':')"
if [[ "$normalized_signer_output" != *"$expected_signer"* ]]; then
  echo "Acceptance candidate does not use the stable UpLock certificate." >&2
  exit 1
fi

echo "UpLock acceptance candidate passed host/device gates and signer verification."
echo "USB/ADB QA only; do not distribute or copy this file into dist/."
echo "APK: $candidate_apk"
echo "Bytes: $(wc -c < "$candidate_apk" | tr -d ' ')"
if command -v sha256sum >/dev/null 2>&1; then
  echo "SHA-256: $(sha256sum "$candidate_apk" | awk '{print $1}')"
else
  echo "SHA-256: $(shasum -a 256 "$candidate_apk" | awk '{print $1}')"
fi
