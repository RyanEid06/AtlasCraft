#!/usr/bin/env bash
set -euo pipefail
log="$(mktemp)"
trap 'rm -f -- "$log"' EXIT
build() { bash android/gradlew -p native --no-daemon --stacktrace "$@"; }
if build "$@" 2>&1 | tee "$log"; then
  exit 0
fi
# Retry only a Maven transport throttle/gateway error. A compilation, lint or test failure
# must fail the job, and the entire requested test/build sequence still runs on a retry.
if grep -Eq 'Received status code (429|502|503|504) from server' "$log" &&
   ! grep -Eq 'There were failing tests|Compilation error|Lint found [1-9][0-9]* errors' "$log"; then
  echo 'Transient Maven transport failure; retrying the complete Gradle verification in 25 seconds.'
  sleep 25
  build "$@"
else
  exit 1
fi
