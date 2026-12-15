#!/usr/bin/env bash
# Starts a fresh CI-only AVD; never target a connected phone or existing local emulator.
set -euo pipefail
a="$ANDROID_HOME/platform-tools/adb"
emulator="$ANDROID_HOME/emulator/emulator"
serial=emulator-5564
out=native/build/ci-qa
mkdir -p "$out"
if "$a" devices | grep -q "^$serial"; then
  echo "Refusing to test against an existing emulator on $serial" >&2
  exit 1
fi
"$emulator" -avd atlas-ci -port 5564 -no-window -no-snapshot -no-audio -gpu swiftshader   >"$out/emulator.log" 2>&1 &
pid=$!
trap 'kill "$pid" 2>/dev/null || true' EXIT
timeout 300 "$a" -s "$serial" wait-for-device
test "$("$a" -s "$serial" emu avd name | head -n 1 | tr -d "\r")" = atlas-ci
for i in {1..150}; do
  if [[ "$("$a" -s "$serial" shell getprop sys.boot_completed | tr -d "\r")" == 1 ]]; then break; fi
  sleep 2
done
test "$("$a" -s "$serial" shell getprop sys.boot_completed | tr -d "\r")" = 1
"$a" -s "$serial" shell input keyevent 82
"$a" -s "$serial" shell cmd connectivity airplane-mode enable
"$a" -s "$serial" shell svc wifi disable
test "$("$a" -s "$serial" shell settings get global airplane_mode_on | tr -d "\r")" = 1
"$a" -s "$serial" install -t native/app/build/outputs/apk/debug/app-debug.apk
"$a" -s "$serial" install -t native/app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
"$a" -s "$serial" shell am instrument -w   com.ryaneid.atlascraft.nativev2.test/androidx.test.runner.AndroidJUnitRunner | tee "$out/instrumentation.txt"
grep -Eq '^OK \([1-9][0-9]* tests?\)' "$out/instrumentation.txt"
if grep -Eq 'FAILURES|INSTRUMENTATION_FAILED|INSTRUMENTATION_ABORTED|Process crashed' "$out/instrumentation.txt"; then
  exit 1
fi
