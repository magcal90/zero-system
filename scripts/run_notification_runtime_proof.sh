#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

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

for cmd in docker uuidgen python3; do
  if ! command -v "$cmd" >/dev/null 2>&1; then
    echo "Missing required command: $cmd" >&2
    exit 1
  fi
done

echo "[NOTIF-PROOF] Starting runtime stack..."
./scripts/run_int001_happy_path.sh >/tmp/notif-proof-int001.log 2>&1

RACE_ID="$(uuidgen | tr '[:upper:]' '[:lower:]')"
MEETING_ID="$(uuidgen | tr '[:upper:]' '[:lower:]')"
SETTLEMENT_ID="$(uuidgen | tr '[:upper:]' '[:lower:]')"
NOW_UTC="$(date -u +"%Y-%m-%dT%H:%M:%SZ")"

echo "[NOTIF-PROOF] Creating + opening race ${RACE_ID}..."
curl_in_stack -fsS -X POST "http://event-service:8080/api/v1/races" \
  -H "Content-Type: application/json" \
  -d "{
    \"raceId\":\"$RACE_ID\",
    \"meetingId\":\"$MEETING_ID\",
    \"raceNumber\":9,
    \"scheduledStartTime\":\"$NOW_UTC\",
    \"meetingName\":\"NOTIF-PROOF Meeting\",
    \"venue\":\"NOTIF-PROOF Venue\",
    \"pools\":[{\"poolId\":\"$RACE_ID\",\"poolCode\":\"WIN\"}]
  }" >/tmp/notif-proof-race.json

curl_in_stack -fsS -X POST "http://event-service:8080/api/v1/races/$RACE_ID/open" \
  -H "Content-Type: application/json" \
  -d "{\"occurredAt\":\"$NOW_UTC\"}" >/dev/null

check_notification() {
  local workflow_id="$1"
  local status="$2"
  local json
  json="$(curl_in_stack -fsS "http://notification-service:8080/api/v1/notifications?status=${status}")"
  WORKFLOW_ID="$workflow_id" STATUS_NAME="$status" JSON_BLOB="$json" python3 - <<'PY'
import json
import os

workflow_id = os.environ["WORKFLOW_ID"]
status = os.environ["STATUS_NAME"]
items = json.loads(os.environ["JSON_BLOB"])
for item in items:
    if item.get("workflowId") == workflow_id:
        print(json.dumps({"status": status, "notificationId": item.get("notificationId"), "message": item.get("message")}))
        raise SystemExit(0)
raise SystemExit(1)
PY
}

race_output=""
if wait_until 60 2 check_notification "$RACE_ID" FAILED; then
  race_output="$(check_notification "$RACE_ID" FAILED)"
elif wait_until 60 2 check_notification "$RACE_ID" DISPATCHED; then
  race_output="$(check_notification "$RACE_ID" DISPATCHED)"
else
  echo "[NOTIF-PROOF] Notification proof failed: no FAILED or DISPATCHED notification found for race ${RACE_ID}" >&2
  exit 1
fi

SETTLEMENT_EVENT_ID="$(uuidgen | tr '[:upper:]' '[:lower:]')"
echo "[NOTIF-PROOF] Publishing settlement completed event ${SETTLEMENT_ID}..."
compose exec -T kafka bash -lc "cat <<'JSON' | /opt/kafka/bin/kafka-console-producer.sh --bootstrap-server kafka:9092 --topic zero.settlement.evt.v1 >/dev/null
{\"eventId\":\"${SETTLEMENT_EVENT_ID}\",\"eventType\":\"betting.settlement.completed.v1\",\"eventVersion\":\"v1\",\"occurredAt\":\"${NOW_UTC}\",\"producedAt\":\"${NOW_UTC}\",\"source\":\"settlement-service\",\"correlationId\":\"${SETTLEMENT_ID}\",\"partitionKey\":\"${SETTLEMENT_ID}\",\"payload\":{\"settlementId\":\"${SETTLEMENT_ID}\",\"poolId\":\"${RACE_ID}\",\"totalPayout\":1200,\"totalBets\":83,\"status\":\"COMPLETED\",\"completedAt\":\"${NOW_UTC}\",\"currency\":\"USD\"}}
JSON"

settlement_output=""
if wait_until 60 2 check_notification "$SETTLEMENT_ID" FAILED; then
  settlement_output="$(check_notification "$SETTLEMENT_ID" FAILED)"
elif wait_until 60 2 check_notification "$SETTLEMENT_ID" DISPATCHED; then
  settlement_output="$(check_notification "$SETTLEMENT_ID" DISPATCHED)"
else
  echo "[NOTIF-PROOF] Notification proof failed: no FAILED or DISPATCHED notification found for settlement ${SETTLEMENT_ID}" >&2
  exit 1
fi

RACE_OUTPUT="$race_output" SETTLEMENT_OUTPUT="$settlement_output" python3 - <<'PY' >/tmp/notif-proof-result.json
import json
import os

print(json.dumps({
    "raceNotification": json.loads(os.environ["RACE_OUTPUT"]),
    "settlementNotification": json.loads(os.environ["SETTLEMENT_OUTPUT"]),
}))
PY
cat /tmp/notif-proof-result.json
echo "[NOTIF-PROOF] Success. Evidence: /tmp/notif-proof-result.json"
