#!/usr/bin/env bash
set -euo pipefail

project_root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
sdk_root="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}"
device_serial="${1:-}"

if [[ -z "$sdk_root" ]]; then
  echo "ANDROID_SDK_ROOT or ANDROID_HOME must point to the Android SDK." >&2
  exit 1
fi

adb="$sdk_root/platform-tools/adb"
apk_signer="$sdk_root/build-tools/35.0.0/apksigner"
serial_args=()
if [[ -n "$device_serial" ]]; then
  serial_args=(-s "$device_serial")
fi

if [[ "$($adb "${serial_args[@]}" shell getprop ro.kernel.qemu | tr -d '\r')" != "1" ]]; then
  echo "This destructive fixture probe is emulator-only. Use the manual checklist for a physical phone." >&2
  exit 1
fi

debug_apk="$project_root/app/build/outputs/apk/debug/app-debug.apk"
debug_test_apk="$project_root/app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk"
probe_directory="$project_root/app/build/upgrade-probe"
base_apk="$probe_directory/UpLock-upgrade-probe-v2.apk"
upgrade_apk="$probe_directory/UpLock-upgrade-probe-v3.apk"
test_apk="$probe_directory/UpLock-upgrade-probe-test.apk"
expected_signer="3c4deeadc1a12fa36c605a6d9bc012ba82b11de5af83695c4925ac4a1a5cab49"

run_probe_test() {
  local method_name="$1"
  local output
  if ! output="$($adb "${serial_args[@]}" shell am instrument -w -e class \
    "com.uplock.alarm.UpgradePersistenceProbeTest#$method_name" \
    com.uplock.alarm.test/androidx.test.runner.AndroidJUnitRunner 2>&1)"; then
    printf '%s\n' "$output"
    echo "Upgrade persistence probe failed: $method_name" >&2
    exit 1
  fi
  printf '%s\n' "$output"
  if ! grep -Eq '^OK \(' <<<"$output" || grep -Eq 'FAILURES|Process crashed|shortMsg=' <<<"$output"; then
    echo "Upgrade persistence probe failed: $method_name" >&2
    exit 1
  fi
}

cd "$project_root"
mkdir -p "$probe_directory"
./gradlew --no-daemon assembleDebug assembleDebugAndroidTest \
  -PuplockVersionCode=2 -PuplockVersionName=upgrade-probe-v2
cp "$debug_apk" "$base_apk"
cp "$debug_test_apk" "$test_apk"

./gradlew --no-daemon assembleDebug \
  -PuplockVersionCode=3 -PuplockVersionName=upgrade-probe-v3
cp "$debug_apk" "$upgrade_apk"

for apk in "$base_apk" "$upgrade_apk"; do
  signer_output="$($apk_signer verify --print-certs "$apk")"
  normalized_signer_output="$(printf '%s' "$signer_output" | tr '[:upper:]' '[:lower:]' | tr -d ':')"
  if [[ "$normalized_signer_output" != *"$expected_signer"* ]]; then
    echo "Upgrade probe requires both APKs to use the stable UpLock signer: $apk" >&2
    exit 1
  fi
done

$adb "${serial_args[@]}" uninstall com.uplock.alarm >/dev/null 2>&1 || true
$adb "${serial_args[@]}" uninstall com.uplock.alarm.test >/dev/null 2>&1 || true
$adb "${serial_args[@]}" install "$base_apk"
$adb "${serial_args[@]}" install "$test_apk"
run_probe_test seedVersionTwoFixture
$adb "${serial_args[@]}" install -r "$upgrade_apk"
run_probe_test verifyVersionThreeFixture

echo "Stable-signer emulator upgrade probe passed and retained all alarm fields and the NFC credential."
