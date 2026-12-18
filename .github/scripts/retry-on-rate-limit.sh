#!/usr/bin/env bash
# Runs a command, and runs it again if (and only if) it failed on a download rate limit: Gradle's
# "status code 429" (Too Many Requests) from Maven Central or the Gradle Plugin Portal, or Docker Hub's
# "toomanyrequests" on an image pull. A busy moment on the shared runners can fail a build that has
# nothing wrong with it (2026-12-01, 12-07, 12-14). Any other failure is reported at once, untouched,
# so a real build or test failure is never retried into a pass.
#
# Usage: retry-on-rate-limit.sh <command> [args...]
# Up to 3 attempts, waiting 60s then 120s between them.
set -uo pipefail

attempts=3
log=$(mktemp)
trap 'rm -f "$log"' EXIT

for attempt in $(seq 1 "$attempts"); do
  "$@" 2>&1 | tee "$log"
  status=${PIPESTATUS[0]}
  [ "$status" -eq 0 ] && exit 0
  if ! grep -qE "status code 429|toomanyrequests" "$log"; then
    exit "$status"
  fi
  if [ "$attempt" -lt "$attempts" ]; then
    wait=$((60 * attempt))
    echo "::warning::Rate limited (HTTP 429) on attempt $attempt of $attempts; retrying in ${wait}s."
    sleep "$wait"
  fi
done
echo "::error::Still rate limited (HTTP 429) after $attempts attempts."
exit "$status"
