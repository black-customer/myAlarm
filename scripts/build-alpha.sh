#!/usr/bin/env bash
set -euo pipefail

if [[ $# -ne 1 ]]; then
  echo "Usage: scripts/build-alpha.sh <physical-evidence-path>" >&2
  exit 1
fi

project_root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
evidence_path="$(cd "$(dirname "$1")" && pwd)/$(basename "$1")"
release_apk="$project_root/app/build/outputs/apk/release/app-release.apk"
release_metadata="$project_root/app/build/outputs/apk/release/output-metadata.json"
distribution_directory="$project_root/dist"
distribution_apk="$distribution_directory/UpLock-alpha-0.2.0-alpha.2.apk"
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
bash scripts/assert-alpha2-evidence.sh "$evidence_path"
bash scripts/verify.sh
bash scripts/verify-device.sh
./gradlew --no-daemon --stacktrace \
  "-PuplockPhysicalEvidence=$evidence_path" \
  verifyAlphaSigningConfiguration verifyReleaseMergedManifestPolicy assembleRelease

if [[ ! -f "$release_metadata" ]] ||
  ! grep -Eq '"versionCode"[[:space:]]*:[[:space:]]*3([,[:space:]]|$)' "$release_metadata" ||
  ! grep -Eq '"versionName"[[:space:]]*:[[:space:]]*"0\.2\.0-alpha\.2"' "$release_metadata"; then
  echo "Refusing to publish a release whose metadata is not 0.2.0-alpha.2 (versionCode 3)." >&2
  exit 1
fi

signer_output="$($apk_signer verify --print-certs "$release_apk")"
normalized_signer_output="$(printf '%s' "$signer_output" | tr '[:upper:]' '[:lower:]' | tr -d ':')"
if [[ "$normalized_signer_output" != *"$expected_signer"* ]]; then
  echo "Refusing to publish an APK signed by an unexpected certificate." >&2
  exit 1
fi

mkdir -p "$distribution_directory"
cp "$release_apk" "$distribution_apk"

echo "UpLock signed alpha passed the quality gate and signer verification."
echo "APK: $distribution_apk"
echo "Bytes: $(wc -c < "$distribution_apk" | tr -d ' ')"
if command -v sha256sum >/dev/null 2>&1; then
  echo "SHA-256: $(sha256sum "$distribution_apk" | awk '{print $1}')"
else
  echo "SHA-256: $(shasum -a 256 "$distribution_apk" | awk '{print $1}')"
fi
