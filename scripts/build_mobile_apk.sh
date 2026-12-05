#!/usr/bin/env bash
# Retry transient Maven rate limits only; keep the original compiler failure visible.
set -euo pipefail
log="$(mktemp)"
trap 'rm -f "$log"' EXIT
for attempt in 1 2 3; do
    echo "Android Gradle build attempt $attempt/3"
    set +e
    bash gradlew --no-daemon --stacktrace :app:assembleDebug 2>&1 | tee "$log"
    result=${PIPESTATUS[0]}
    set -e
    if [[ "$result" -eq 0 ]]; then
        exit 0
    fi
    if ! grep -Eiq 'Received status code 429|HTTP[^[:alnum:]]*429|429[^[:alnum:]]+Too Many Requests' "$log"; then
        exit "$result"
    fi
    if [[ "$attempt" -eq 3 ]]; then
        exit "$result"
    fi
    delay=$((attempt * 90))
    echo "Maven rate limited dependency requests; backing off for ${delay}s."
    sleep "$delay"
done
