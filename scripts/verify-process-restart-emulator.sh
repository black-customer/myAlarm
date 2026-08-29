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
serial_args=()
if [[ -n "$device_serial" ]]; then
  serial_args=(-s "$device_serial")
fi

if [[ "$($adb "${serial_args[@]}" shell getprop ro.kernel.qemu | tr -d '\r')" != "1" ]]; then
  echo "This destructive process-restart probe is emulator-only." >&2
  exit 1
fi

cleanup() {
  $adb "${serial_args[@]}" shell am force-stop com.uplock.alarm >/dev/null 2>&1 || true
}
trap cleanup EXIT

run_probe_test() {
  local method_name="$1"
  local output
  if ! output="$($adb "${serial_args[@]}" shell am instrument -w -e class \
    "com.uplock.alarm.UpgradePersistenceProbeTest#$method_name" \
    com.uplock.alarm.test/androidx.test.runner.AndroidJUnitRunner 2>&1)"; then
    printf '%s\n' "$output"
    echo "Process-restart probe failed: $method_name" >&2
    exit 1
  fi
  printf '%s\n' "$output"
  if ! grep -Eq '^OK \(' <<<"$output" || grep -Eq 'FAILURES|Process crashed|shortMsg=' <<<"$output"; then
    echo "Process-restart probe failed: $method_name" >&2
    exit 1
  fi
}

get_app_pid() {
  $adb "${serial_args[@]}" shell pidof com.uplock.alarm | tr -d '\r' | awk '{print $1}'
}

cd "$project_root"
./gradlew --no-daemon assembleDebug assembleDebugAndroidTest
$adb "${serial_args[@]}" install -r app/build/outputs/apk/debug/app-debug.apk
$adb "${serial_args[@]}" install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
$adb "${serial_args[@]}" shell pm grant com.uplock.alarm android.permission.POST_NOTIFICATIONS
$adb "${serial_args[@]}" shell appops set com.uplock.alarm SCHEDULE_EXACT_ALARM allow

run_probe_test scheduleProcessRestartFixture
original_pid=""
for _ in $(seq 1 60); do
  candidate_pid="$(get_app_pid || true)"
  services="$($adb "${serial_args[@]}" shell dumpsys activity services com.uplock.alarm)"
  if [[ -n "$candidate_pid" ]] && grep -q 'AlarmRingingService' <<<"$services" &&
    grep -q 'isForeground=true' <<<"$services"; then
    original_pid="$candidate_pid"
    break
  fi
  sleep 0.25
done
if [[ -z "$original_pid" ]]; then
  echo "The scheduled alarm did not establish a foreground ringing Service." >&2
  exit 1
fi

$adb "${serial_args[@]}" shell run-as com.uplock.alarm kill -9 "$original_pid"
restarted_pid=""
for _ in $(seq 1 120); do
  candidate_pid="$(get_app_pid || true)"
  services="$($adb "${serial_args[@]}" shell dumpsys activity services com.uplock.alarm)"
  if [[ -n "$candidate_pid" && "$candidate_pid" != "$original_pid" ]] &&
    grep -q 'AlarmRingingService' <<<"$services" && grep -q 'isForeground=true' <<<"$services"; then
    restarted_pid="$candidate_pid"
    break
  fi
  sleep 0.25
done
if [[ -z "$restarted_pid" ]]; then
  echo "Android did not restart the START_STICKY ringing Service after process death." >&2
  exit 1
fi

$adb "${serial_args[@]}" shell am start -W -n com.uplock.alarm/.MainActivity >/dev/null
ringing_activity_resumed=false
for _ in $(seq 1 40); do
  if $adb "${serial_args[@]}" shell dumpsys activity activities |
    grep -Eq 'topResumedActivity=.*com\.uplock\.alarm/\.AlarmRingingActivity'; then
    ringing_activity_resumed=true
    break
  fi
  sleep 0.25
done
if [[ "$ringing_activity_resumed" != true ]]; then
  echo "Opening UpLock after process restart did not resume AlarmRingingActivity." >&2
  exit 1
fi

echo "Emulator process-death probe passed: START_STICKY restarted ringing and launcher entry returned to the challenge Activity."
