#!/usr/bin/env bash
set -euo pipefail

project_root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$project_root"

./gradlew --no-daemon --stacktrace connectedDebugAndroidTest

echo "UpLock device gate passed: debug instrumented tests completed on the connected Android target."
