#!/usr/bin/env bash
set -euo pipefail

MAX_WAIT_SECONDS="${MAX_WAIT_SECONDS:-180}"
BOOT_WAIT_SECONDS="${BOOT_WAIT_SECONDS:-120}"
WORKFLOW_API_URL="${WORKFLOW_API_URL:-http://localhost:8087}"

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "${ROOT_DIR}"

EVENT_LOG="/tmp/rollbet-orchestrator-events.log"
WORKFLOW_JSON="/tmp/rollbet-workflow.json"

log() {
  printf '[ROLLBET-RUNTIME] %s\n' "$*"
}

in_kafka() {
  docker compose exec -T kafka "$@"
}

in_postgres() {
  docker compose exec -T postgres "$@"
}

deadline_after() {
  local seconds="$1"
  echo $(( $(date +%s) + seconds ))
}

wait_for_http() {
  local url="$1"
  local deadline
  deadline="$(deadline_after "${BOOT_WAIT_SECONDS}")"
  while (( "$(date +%s)" < deadline )); do
    if curl -fsS "${url}" >/dev/null 2>&1; then
      return 0
    fi
    sleep 2
  done
  return 1
}

cleanup() { :; }
trap cleanup EXIT

log "Starting prerequisite infrastructure and orchestrator runtime"
docker compose up -d --build postgres kafka orchestrator-service >/dev/null

log "Ensuring orchestrator DB role/database"
in_postgres psql -U postgres -d postgres -c "CREATE ROLE orchestrator LOGIN PASSWORD 'orchestrator';" >/dev/null 2>&1 || true
in_postgres psql -U postgres -d postgres -c "CREATE DATABASE orchestrator OWNER orchestrator;" >/dev/null 2>&1 || true

log "Ensuring required topics"
for topic in zero.wagering.evt.v1 zero.settlement.evt.v1 zero.orchestrator.evt.v1; do
  in_kafka /opt/kafka/bin/kafka-topics.sh \
    --bootstrap-server kafka:9092 \
    --create --if-not-exists \
    --topic "${topic}" \
    --partitions 3 \
    --replication-factor 1 >/dev/null
done

if ! wait_for_http "${WORKFLOW_API_URL}/actuator/health"; then
  log "Orchestrator health endpoint did not become ready in time"
  docker compose logs --tail=120 orchestrator-service || true
  exit 1
fi

workflow_id="$(cat /proc/sys/kernel/random/uuid)"
bet_id="bet-roll-runtime-1"
occurred_at="$(date -u +%Y-%m-%dT%H:%M:%SZ)"

roll_bet_placed_json="$(cat <<JSON
{"eventId":"$(cat /proc/sys/kernel/random/uuid)","eventType":"roll-bet.placed.v1","eventVersion":"v1","occurredAt":"${occurred_at}","producedAt":"${occurred_at}","source":"wagering-service","correlationId":"${workflow_id}","partitionKey":"${workflow_id}","payload":{"rollBetId":"${workflow_id}","betId":"${bet_id}","totalLegs":1,"legs":[{"legNumber":1}],"initialStake":{"units":10,"nanos":0,"currencyCode":"HKD"}}}
JSON
)"

leg_settled_json="$(cat <<JSON
{"eventId":"$(cat /proc/sys/kernel/random/uuid)","eventType":"leg.settled.v1","eventVersion":"v1","occurredAt":"${occurred_at}","producedAt":"${occurred_at}","source":"settlement-service","correlationId":"${workflow_id}","partitionKey":"${workflow_id}","payload":{"workflowId":"${workflow_id}","betId":"${bet_id}","ticketId":"ticket-roll-runtime-1","poolId":"pool-roll-runtime-1","raceId":"race-roll-runtime-1","legNumber":1,"outcome":"WIN","carryForwardAmount":10.0,"payoutAmount":12.0,"refundAmount":0.0,"currency":"HKD","finalLeg":true,"settledAt":"${occurred_at}","remarks":"runtime-proof"}}
JSON
)"

log "Publishing roll-bet.placed.v1"
printf '%s\n' "${roll_bet_placed_json}" | in_kafka /opt/kafka/bin/kafka-console-producer.sh \
  --bootstrap-server kafka:9092 \
  --topic zero.wagering.evt.v1 >/dev/null

sleep 2

log "Publishing leg.settled.v1"
printf '%s\n' "${leg_settled_json}" | in_kafka /opt/kafka/bin/kafka-console-producer.sh \
  --bootstrap-server kafka:9092 \
  --topic zero.settlement.evt.v1 >/dev/null

sleep 3

log "Collecting orchestrator events"
in_kafka /opt/kafka/bin/kafka-console-consumer.sh \
  --bootstrap-server kafka:9092 \
  --topic zero.orchestrator.evt.v1 \
  --from-beginning \
  --timeout-ms 10000 \
  --max-messages 50 >"${EVENT_LOG}" || true

if ! grep -q '"eventType":"roll-bet.continued.v1"' "${EVENT_LOG}"; then
  log "Missing roll-bet.continued.v1 in ${EVENT_LOG}"
  exit 1
fi

if ! grep -q '"eventType":"roll-bet.completed.v1"' "${EVENT_LOG}"; then
  log "Missing roll-bet.completed.v1 in ${EVENT_LOG}"
  exit 1
fi

if ! grep -q "\"rollBetId\":\"${workflow_id}\"" "${EVENT_LOG}"; then
  log "Missing workflow correlation in orchestrator events"
  exit 1
fi

log "Querying workflow status"
curl -fsS "${WORKFLOW_API_URL}/api/v1/workflows/${workflow_id}" >"${WORKFLOW_JSON}"
if ! grep -q '"status":"COMPLETED"' "${WORKFLOW_JSON}"; then
  log "Workflow did not reach COMPLETED state: $(cat "${WORKFLOW_JSON}")"
  exit 1
fi

log "SUCCESS"
log "workflowId=${workflow_id}"
log "events=${EVENT_LOG}"
log "workflow=${WORKFLOW_JSON}"
