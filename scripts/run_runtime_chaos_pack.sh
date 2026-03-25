#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

CONNECT_URL="${CONNECT_URL:-http://localhost:18083}"
SUMMARY_JSON="${SUMMARY_JSON:-/tmp/runtime-chaos-pack-summary.json}"
INT001_LOG="${INT001_LOG:-/tmp/runtime-chaos-pack-int001.log}"
RECOVERY_LOG="${RECOVERY_LOG:-/tmp/runtime-chaos-pack-rollbet-recovery.log}"
REUSE_RUNTIME=0

if docker compose version >/dev/null 2>&1; then
  DOCKER_COMPOSE=(docker compose)
elif command -v docker-compose >/dev/null 2>&1; then
  DOCKER_COMPOSE=(docker-compose)
else
  echo "Missing required command: docker compose or docker-compose" >&2
  exit 1
fi

compose() {
  "${DOCKER_COMPOSE[@]}" "$@"
}

curl_in_stack() {
  docker run --rm --network zero-system_default curlimages/curl:8.8.0 "$@"
}

wait_until() {
  local timeout_sec="$1"
  local interval_sec="$2"
  shift 2
  local start_ts
  local now_ts
  start_ts="$(date +%s)"
  while true; do
    if "$@"; then
      return 0
    fi
    now_ts="$(date +%s)"
    if (( now_ts - start_ts >= timeout_sec )); then
      return 1
    fi
    sleep "$interval_sec"
  done
}

require_cmd() {
  if ! command -v "$1" >/dev/null 2>&1; then
    echo "Missing required command: $1" >&2
    exit 1
  fi
}

for cmd in docker curl python3 uuidgen; do
  require_cmd "$cmd"
done

while [[ $# -gt 0 ]]; do
  case "$1" in
    --reuse-runtime)
      REUSE_RUNTIME=1
      shift
      ;;
    --help|-h)
      cat <<'EOF'
Usage: ./scripts/run_runtime_chaos_pack.sh [--reuse-runtime]

  --reuse-runtime  Skip INT-001 bootstrap and reuse current running stack.
EOF
      exit 0
      ;;
    *)
      echo "Unknown argument: $1" >&2
      exit 1
      ;;
  esac
done

check_connector_running() {
  local connector_name="$1"
  local status_json
  status_json="$(curl -fsS "${CONNECT_URL}/connectors/${connector_name}/status" 2>/dev/null)" || return 1
  STATUS_JSON="$status_json" python3 - <<'PY'
import json
import os
status = json.loads(os.environ["STATUS_JSON"])
connector_state = status.get("connector", {}).get("state")
task_states = [t.get("state") for t in status.get("tasks", [])]
if connector_state == "RUNNING" and task_states and all(s == "RUNNING" for s in task_states):
    raise SystemExit(0)
raise SystemExit(1)
PY
}

check_notification_present() {
  local workflow_id="$1"
  local failed_json
  local dispatched_json
  failed_json="$(curl_in_stack -fsS "http://notification-service:8080/api/v1/notifications?status=FAILED")" || return 1
  dispatched_json="$(curl_in_stack -fsS "http://notification-service:8080/api/v1/notifications?status=DISPATCHED")" || return 1
  WORKFLOW_ID="$workflow_id" FAILED_JSON="$failed_json" DISPATCHED_JSON="$dispatched_json" python3 - <<'PY'
import json
import os
workflow_id = os.environ["WORKFLOW_ID"]
items = json.loads(os.environ["FAILED_JSON"]) + json.loads(os.environ["DISPATCHED_JSON"])
for item in items:
    if item.get("workflowId") == workflow_id:
        raise SystemExit(0)
raise SystemExit(1)
PY
}

check_notification_health() {
  curl_in_stack -fsS "http://notification-service:8080/actuator/health" | grep -q '"status":"UP"'
}

drill_connector_restart() {
  local connector_name="settlement-outbox-connector"
  echo "[CHAOS] Drill connector restart: ${connector_name}"
  check_connector_running "$connector_name"
  curl -fsS -X POST "${CONNECT_URL}/connectors/${connector_name}/restart?includeTasks=true" >/dev/null
  wait_until 60 2 check_connector_running "$connector_name"
}

drill_notification_consumer_pause() {
  local settlement_id
  local event_id
  local now_utc
  settlement_id="$(uuidgen | tr '[:upper:]' '[:lower:]')"
  event_id="$(uuidgen | tr '[:upper:]' '[:lower:]')"
  now_utc="$(date -u +"%Y-%m-%dT%H:%M:%SZ")"

  echo "[CHAOS] Drill notification consumer pause/resume"
  compose stop notification-service >/dev/null

  compose exec -T kafka bash -lc "cat <<'JSON' | /opt/kafka/bin/kafka-console-producer.sh --bootstrap-server kafka:9092 --topic zero.settlement.evt.v1 >/dev/null
{\"eventId\":\"${event_id}\",\"eventType\":\"betting.settlement.completed.v1\",\"eventVersion\":\"v1\",\"occurredAt\":\"${now_utc}\",\"producedAt\":\"${now_utc}\",\"source\":\"settlement-service\",\"correlationId\":\"${settlement_id}\",\"partitionKey\":\"${settlement_id}\",\"payload\":{\"settlementId\":\"${settlement_id}\",\"poolId\":\"pool-chaos-1\",\"totalPayout\":10,\"totalBets\":1,\"status\":\"COMPLETED\",\"completedAt\":\"${now_utc}\",\"currency\":\"USD\"}}
JSON"

  compose start notification-service >/dev/null
  wait_until 60 2 check_notification_health
  wait_until 90 2 check_notification_present "$settlement_id"
}

run_drill() {
  local name="$1"
  local evidence_path="$2"
  shift 2

  if "$@"; then
    DRILL_RESULTS+=$'\n'"$(python3 - "$name" "PASS" "$evidence_path" <<'PY'
import json, sys
name, status, evidence = sys.argv[1:]
print(json.dumps({"drill": name, "status": status, "evidence": evidence}, separators=(",", ":")))
PY
)"
    echo "[CHAOS] ${name}: PASS"
  else
    DRILL_RESULTS+=$'\n'"$(python3 - "$name" "FAIL" "$evidence_path" <<'PY'
import json, sys
name, status, evidence = sys.argv[1:]
print(json.dumps({"drill": name, "status": status, "evidence": evidence}, separators=(",", ":")))
PY
)"
    echo "[CHAOS] ${name}: FAIL" >&2
    return 1
  fi
  return 0
}

DRILL_RESULTS=""
overall_status="PASS"

if [[ "$REUSE_RUNTIME" == "1" ]]; then
  echo "[CHAOS] Reusing current runtime; skipping INT-001 bootstrap"
  if ! check_connector_running "settlement-outbox-connector"; then
    echo "[CHAOS] settlement-outbox-connector is not RUNNING; falling back to INT-001 bootstrap"
    REUSE_RUNTIME=0
  fi
fi

if [[ "$REUSE_RUNTIME" == "0" ]]; then
  echo "[CHAOS] Bootstrapping deterministic baseline with INT-001..."
  baseline_ok=0
  for attempt in 1 2; do
    if ./scripts/run_int001_happy_path.sh >"$INT001_LOG" 2>&1; then
      baseline_ok=1
      break
    fi
    echo "[CHAOS] INT-001 bootstrap attempt ${attempt} failed; retrying once..."
    sleep 5
  done
  if [[ "$baseline_ok" == "0" ]]; then
    overall_status="FAIL"
  fi
fi

if [[ "$overall_status" == "PASS" ]]; then
  run_drill "connector-restart" "$INT001_LOG" drill_connector_restart || overall_status="FAIL"
fi
if [[ "$overall_status" == "PASS" ]]; then
  run_drill "consumer-pause-notification" "$INT001_LOG" drill_notification_consumer_pause || overall_status="FAIL"
fi

if [[ "$overall_status" == "PASS" ]]; then
  echo "[CHAOS] Running transient outage recovery drill (roll-bet)..."
  if ./scripts/run_rollbet_recovery_proof.sh >"$RECOVERY_LOG" 2>&1; then
    DRILL_RESULTS+=$'\n'"$(python3 - "transient-orchestrator-outage" "PASS" "$RECOVERY_LOG" <<'PY'
import json, sys
name, status, evidence = sys.argv[1:]
print(json.dumps({"drill": name, "status": status, "evidence": evidence}, separators=(",", ":")))
PY
)"
    echo "[CHAOS] transient-orchestrator-outage: PASS"
  else
    DRILL_RESULTS+=$'\n'"$(python3 - "transient-orchestrator-outage" "FAIL" "$RECOVERY_LOG" <<'PY'
import json, sys
name, status, evidence = sys.argv[1:]
print(json.dumps({"drill": name, "status": status, "evidence": evidence}, separators=(",", ":")))
PY
)"
    echo "[CHAOS] transient-orchestrator-outage: FAIL" >&2
    overall_status="FAIL"
  fi
fi

generated_at="$(date -u +"%Y-%m-%dT%H:%M:%SZ")"
python3 - "$generated_at" "$overall_status" "$DRILL_RESULTS" >"$SUMMARY_JSON" <<'PY'
import json
import sys

generated_at, overall, rows = sys.argv[1:]
drills = []
for line in rows.splitlines():
    line = line.strip()
    if not line:
        continue
    drills.append(json.loads(line))
print(json.dumps({
    "generatedAt": generated_at,
    "overallStatus": overall,
    "drills": drills
}, indent=2))
PY

echo "[CHAOS] Summary artifact: $SUMMARY_JSON"
cat "$SUMMARY_JSON"

if [[ "$overall_status" != "PASS" ]]; then
  exit 1
fi
