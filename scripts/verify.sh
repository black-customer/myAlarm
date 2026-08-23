#!/usr/bin/env bash
set -euo pipefail

project_root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$project_root"

./gradlew --no-daemon --stacktrace \
  verifyProjectGuardrails \
  verifyMergedManifestPolicy \
  testDebugUnitTest \
  lintDebug \
  assembleDebug

echo "UpLock quality gate passed: policies, JVM tests, Android Lint, and debug APK build."
