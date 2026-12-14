#!/usr/bin/env bash
# End-to-end check against a running stack (Camunda + worker app).
# Sends 5 readings and expects: 5 more instances COMPLETED in Camunda and 2 more alerts in the app.
# Counts are compared with what existed before, so it can run more than once on the same stack.
set -euo pipefail

APP="${APP:-http://localhost:8090}"
CAMUNDA="${CAMUNDA:-http://localhost:8080}"
TIMEOUT_SECONDS="${TIMEOUT_SECONDS:-120}"

count_alerts() {
  local body
  body=$(curl -fs "$APP/api/alerts")
  # grep fails when there is no alert yet, and with pipefail that would stop the script
  { grep -o '"alertId"' <<<"$body" || true; } | wc -l | tr -d ' '
}

# no jq on purpose, so it also runs on a laptop without extra tools
count_completed_instances() {
  curl -fs -u demo:demo -X POST "$CAMUNDA/v2/process-instances/search" \
    -H "Content-Type: application/json" \
    -d '{"filter": {"processDefinitionId": "sensor-alert-process", "state": "COMPLETED"}}' \
    | sed -n 's/.*"totalItems":[[:space:]]*\([0-9]*\).*/\1/p'
}

wait_until() {
  local description="$1"
  shift
  local deadline=$((SECONDS + TIMEOUT_SECONDS))
  until "$@"; do
    if (( SECONDS > deadline )); then
      echo "FAIL: timed out waiting for $description"
      return 1
    fi
    sleep 3
  done
  echo "OK: $description"
}

app_is_up() {
  curl -fs "$APP/actuator/health" | grep -Eq '"status":[[:space:]]*"UP"'
}

wait_until "worker app health UP" app_is_up

alerts_before=$(count_alerts)
completed_before=$(count_completed_instances || echo 0)
completed_before=${completed_before:-0}

API="$APP/api/readings" bash "$(dirname "$0")/send-readings.sh"

expected_alerts=$((alerts_before + 2))
expected_completed=$((completed_before + 5))

alerts_created() {
  [[ "$(count_alerts)" -ge "$expected_alerts" ]]
}

# Operate data comes from secondary storage, so it can lag a few seconds behind the engine
instances_completed() {
  local completed
  completed=$(count_completed_instances || echo 0)
  [[ "${completed:-0}" -ge "$expected_completed" ]]
}

wait_until "2 new alerts (warning + critical)" alerts_created
wait_until "5 new instances completed (none stuck or with incident)" instances_completed

echo "Smoke test passed"
