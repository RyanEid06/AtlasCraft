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
if ! "$emulator" -list-avds | tee "$out/available-avds.txt" | grep -Fx atlas-ci; then
  echo "The Android emulator does not recognize the atlas-ci AVD; check ANDROID_AVD_HOME and AVD creation." >&2
  exit 1
fi
"$emulator" -avd atlas-ci -port 5564 -no-window -no-snapshot -no-audio -gpu swiftshader >"$out/emulator.log" 2>&1 &
pid=$!
trap 'kill "$pid" 2>/dev/null || true' EXIT
print_boot_failure() {
  echo "$1" >&2
  tail -n 70 "$out/emulator.log" >&2
  exit 1
}
for i in {1..150}; do
  if ! kill -0 "$pid" 2>/dev/null; then print_boot_failure "The atlas-ci emulator exited during startup."; fi
  if [[ "$("$a" -s "$serial" get-state 2>/dev/null)" == device ]]; then break; fi
  sleep 2
done
[[ "$("$a" -s "$serial" get-state 2>/dev/null)" == device ]] || print_boot_failure "Timed out waiting for adb to see the atlas-ci emulator."
test "$("$a" -s "$serial" emu avd name | head -n 1 | tr -d "\r")" = atlas-ci
for i in {1..150}; do
  if ! kill -0 "$pid" 2>/dev/null; then print_boot_failure "The atlas-ci emulator exited before Android finished booting."; fi
  if [[ "$("$a" -s "$serial" shell getprop sys.boot_completed | tr -d "\r")" == 1 ]]; then break; fi
  sleep 2
done
[[ "$("$a" -s "$serial" shell getprop sys.boot_completed | tr -d "\r")" == 1 ]] || print_boot_failure "Android on atlas-ci did not finish booting."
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
