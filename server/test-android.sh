#!/bin/bash
set -eu
cd "$(dirname "$0")/.."
export ZEST_TEST_ADMIN="$(node -p 'crypto.randomUUID()')"
ADMIN_KEY="$ZEST_TEST_ADMIN" DB_FILE=:memory: PORT=3198 node server/store.mjs &
server=$!
trap 'kill "$server" 2>/dev/null || true' EXIT
sleep 1
kill -0 "$server"
./gradlew -PstoreUrl=http://127.0.0.1:3198 testDebugUnitTest --tests '*.LiveTest' "$@"
