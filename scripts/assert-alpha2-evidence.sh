#!/usr/bin/env bash
set -euo pipefail

if [[ $# -ne 1 ]]; then
  echo "Usage: scripts/assert-alpha2-evidence.sh <physical-evidence-path>" >&2
  exit 1
fi

project_root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
evidence_root="$project_root/docs/evidence/"
evidence_path="$(cd "$(dirname "$1")" && pwd)/$(basename "$1")"

if [[ "$evidence_path" != "$evidence_root"* ]] || [[ ! -f "$evidence_path" ]]; then
  echo "Physical evidence must be a checked-in record under docs/evidence/." >&2
  exit 1
fi

required_patterns=(
  '^Release gate:[[:space:]]*PASS[[:space:]]*$'
  '^Version code:[[:space:]]*3[[:space:]]*$'
  '^Signer SHA-256:[[:space:]]*3C:4D:EE:AD:C1:A1:2F:A3:6C:60:5A:6D:9B:C0:12:BA:82:B1:1D:E5:AF:83:69:5C:49:25:AC:4A:1A:5C:AB:49[[:space:]]*$'
  '^Host quality gate:[[:space:]]*PASS[[:space:]]*$'
  '^Device test gate:[[:space:]]*PASS[[:space:]]*$'
  '^Android 16 emulator regression:[[:space:]]*PASS[[:space:]]*$'
  '^Android 12\+ physical QR core:[[:space:]]*PASS[[:space:]]*$'
  '^In-place upgrade retention:[[:space:]]*PASS[[:space:]]*$'
  '^Invalid credential dismissals:[[:space:]]*0[[:space:]]*$'
  '^NFC acceptance:[[:space:]]*(PASS|NOT COMPLETED)[[:space:]]*$'
  '^Physical device:[[:space:]]*.+[^[:space:]][[:space:]]*$'
  '^Android version:[[:space:]]*.+[^[:space:]][[:space:]]*$'
)

for pattern in "${required_patterns[@]}"; do
  if ! grep -Eq "$pattern" "$evidence_path"; then
    echo "Alpha.2 release evidence is incomplete or not passing: $evidence_path" >&2
    exit 1
  fi
done

if grep -Eq '^(Physical device|Android version):[[:space:]]*(NOT RUN|TBD|NONE)[[:space:]]*$' "$evidence_path"; then
  echo "Alpha.2 release evidence must name the physical device and Android version." >&2
  exit 1
fi

echo "Alpha.2 physical release evidence passed: $evidence_path"
