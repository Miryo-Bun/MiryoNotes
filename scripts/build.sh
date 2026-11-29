#!/usr/bin/env bash
# Builds MiryoNotes from the command line. No Android Studio required.
set -euo pipefail

cd "$(dirname "$0")/.."

: "${JAVA_HOME:=/usr/lib/jvm/java-17-openjdk-amd64}"
: "${ANDROID_HOME:=${ANDROID_SDK_ROOT:-$HOME/Android/Sdk}}"
export JAVA_HOME ANDROID_HOME

MODE="${1:-all}"

echo "JDK:      $JAVA_HOME"
echo "Android:  $ANDROID_HOME"
echo "Mode:     $MODE"
echo

case "$MODE" in
  debug)   ./gradlew --no-daemon assembleDebug ;;
  release) ./gradlew --no-daemon assembleRelease ;;
  test)    ./gradlew --no-daemon test ;;
  all)     ./gradlew --no-daemon clean assembleDebug assembleRelease test ;;
  *)       echo "Usage: $0 [all|debug|release|test]" >&2; exit 2 ;;
esac

echo
echo "APKs:"
find app/build/outputs/apk -name "*.apk" -printf "  %p (%s bytes)\n" 2>/dev/null || true
