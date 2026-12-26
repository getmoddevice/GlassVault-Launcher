#!/usr/bin/env bash
set -uo pipefail

API="$1"
mkdir -p reports-device

./gradlew connectedDebugAndroidTest --stacktrace 2>&1 \
  | tee "reports-device/device-test-api-${API}.log"
EXIT_CODE=${PIPESTATUS[0]}

adb logcat -d > "reports-device/logcat-api-${API}.txt" || true
exit "$EXIT_CODE"
