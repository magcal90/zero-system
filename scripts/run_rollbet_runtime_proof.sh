#!/usr/bin/env bash
set -euo pipefail

MAX_WAIT_SECONDS="${MAX_WAIT_SECONDS:-180}"
BOOT_WAIT_SECONDS="${BOOT_WAIT_SECONDS:-120}"
WORKFLOW_API_URL="${WORKFLOW_API_URL:-http://localhost:8087}"
CONNECT_URL="${CONNECT_URL:-http://localhost:18083}"
PRE_CONNECTOR_PREFLIGHT_TIMEOUT_SEC="${PRE_CONNECTOR_PREFLIGHT_TIMEOUT_SEC:-90}"
POSTGRES_CONN_USAGE_MAX_PCT="${POSTGRES_CONN_USAGE_MAX_PCT:-85}"
CONNECT_RUNNING_TASKS_MAX="${CONNECT_RUNNING_TASKS_MAX:-32}"

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "${ROOT_DIR}"

EVENT_LOG="/tmp/rollbet-orchestrator-events.log"
WORKFLOW_JSON="/tmp/rollbet-workflow.json"
WAGERING_EVENT_LOG="/tmp/rollbet-wagering-events.log"
POOL_COMMAND_LOG="/tmp/rollbet-pool-commands.log"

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

wait_for_postgres() {
  local deadline
  deadline="$(deadline_after "${BOOT_WAIT_SECONDS}")"
  while (( "$(date +%s)" < deadline )); do
    if in_postgres pg_isready -U postgres -d postgres >/dev/null 2>&1; then
      return 0
    fi
    sleep 2
  done
  return 1
}

wait_for_workflow() {
  local workflow_id="$1"
  local deadline
  deadline="$(deadline_after "${MAX_WAIT_SECONDS}")"
  while (( "$(date +%s)" < deadline )); do
    if curl -fsS "${WORKFLOW_API_URL}/api/v1/workflows/${workflow_id}" >/dev/null 2>&1; then
      return 0
    fi
    sleep 2
  done
  return 1
}

wait_for_table() {
  local db_name="$1"
  local table_name="$2"
  local deadline
  deadline="$(deadline_after "${BOOT_WAIT_SECONDS}")"
  while (( "$(date +%s)" < deadline )); do
    if in_postgres psql -U postgres -d "${db_name}" -tAc \
      "SELECT 1 FROM information_schema.tables WHERE table_schema='public' AND table_name='${table_name}'" | grep -q 1; then
      return 0
    fi
    sleep 2
  done
  return 1
}

wait_for_connector() {
  local connector_file="$1"
  local connector_name
  local failed_restart_attempted=0
  local status_json=""
  connector_name="$(python3 - "${connector_file}" <<'PY'
import json
import sys
with open(sys.argv[1], "r", encoding="utf-8") as fh:
    print(json.load(fh)["name"])
PY
)"
  local deadline
  deadline="$(deadline_after "${BOOT_WAIT_SECONDS}")"
  while (( "$(date +%s)" < deadline )); do
    if status_json="$(curl -fsS "${CONNECT_URL}/connectors/${connector_name}/status" 2>/dev/null)"; then
      :
    elif status_json="$(docker compose exec -T connect curl -fsS "http://localhost:8083/connectors/${connector_name}/status" 2>/dev/null)"; then
      :
    else
      sleep 2
      continue
    fi
    local state_code=0
    CONNECTOR_STATUS_JSON="${status_json}" python3 - <<'PY'
import json
import os
import sys

data = json.loads(os.environ["CONNECTOR_STATUS_JSON"])
connector_state = data.get("connector", {}).get("state")
task_states = [task.get("state") for task in data.get("tasks", [])]
if connector_state == "RUNNING" and task_states and all(state == "RUNNING" for state in task_states):
    sys.exit(0)
if connector_state == "FAILED" or any(state == "FAILED" for state in task_states):
    sys.exit(2)
sys.exit(1)
PY
    state_code=$?
    if [[ "${state_code}" == "0" ]]; then
      return 0
    fi
    if [[ "${state_code}" == "2" && "${failed_restart_attempted}" == "0" ]]; then
      log "Connector ${connector_name} has FAILED task state; attempting one restart"
      if curl -fsS -X POST \
        "${CONNECT_URL}/connectors/${connector_name}/restart?includeTasks=true&onlyFailed=true" >/dev/null 2>&1; then
        :
      else
        docker compose exec -T connect curl -fsS -X POST \
          "http://localhost:8083/connectors/${connector_name}/restart?includeTasks=true&onlyFailed=true" >/dev/null 2>&1 || true
      fi
      failed_restart_attempted=1
    fi
    sleep 2
  done
  log "Connector diagnostics for ${connector_name}"
  if [[ -n "${status_json}" ]]; then
    printf '%s\n' "${status_json}" >&2
  fi
  in_postgres psql -U postgres -d postgres -tAc \
    "select 'max=' || current_setting('max_connections') || ',active=' || count(*) from pg_stat_activity;" >&2 || true
  curl -fsS "${CONNECT_URL}/connectors" >&2 || true
  return 1
}

wait_pre_connector_capacity() {
  local deadline usage_pct running_tasks
  deadline="$(deadline_after "${PRE_CONNECTOR_PREFLIGHT_TIMEOUT_SEC}")"

  while (( "$(date +%s)" < deadline )); do
    usage_pct="$(in_postgres psql -U postgres -d postgres -tAc \
      "with s as (select count(*)::float as active from pg_stat_activity),
            m as (select current_setting('max_connections')::float as max_conn)
       select ceil((s.active / nullif(m.max_conn, 0)) * 100)::int from s, m;" 2>/dev/null | tr -d '[:space:]')"
    running_tasks="$(python3 - <<'PY'
import json
import subprocess
import sys
try:
    connectors = json.loads(subprocess.check_output(
        ["curl", "-fsS", "http://localhost:18083/connectors"], text=True
    ))
except Exception:
    print("")
    raise SystemExit(0)
count = 0
for name in connectors:
    try:
        status = json.loads(subprocess.check_output(
            ["curl", "-fsS", f"http://localhost:18083/connectors/{name}/status"], text=True
        ))
    except Exception:
        print("")
        raise SystemExit(0)
    for task in status.get("tasks", []):
        if task.get("state") == "RUNNING":
            count += 1
print(count)
PY
)"
    if [[ -n "${usage_pct}" && -n "${running_tasks}" ]] && \
       (( usage_pct <= POSTGRES_CONN_USAGE_MAX_PCT )) && \
       (( running_tasks <= CONNECT_RUNNING_TASKS_MAX )); then
      log "Preflight connector capacity checks passed (postgres=${usage_pct}%, connectTasks=${running_tasks})"
      return 0
    fi
    sleep 2
  done

  log "Preflight connector capacity checks failed"
  in_postgres psql -U postgres -d postgres -tAc \
    "select 'max=' || current_setting('max_connections') || ',active=' || count(*) from pg_stat_activity;" >&2 || true
  curl -fsS "${CONNECT_URL}/connectors" >&2 || true
  return 1
}

consume_topic_snapshot() {
  local topic="$1"
  local max_messages="$2"
  local output_file="$3"
  local err_file
  err_file="$(mktemp)"
  in_kafka /opt/kafka/bin/kafka-console-consumer.sh \
    --bootstrap-server kafka:9092 \
    --topic "$topic" \
    --from-beginning \
    --timeout-ms 10000 \
    --max-messages "$max_messages" >"${output_file}" 2>"${err_file}" || true
  if [[ -s "${err_file}" ]]; then
    if grep -q 'TimeoutException' "${err_file}"; then
      log "INFO: timed out while sampling ${topic}; continuing with collected messages"
    else
      cat "${err_file}" >&2
    fi
  fi
  rm -f "${err_file}"
}

cleanup() { :; }
trap cleanup EXIT

log "Starting prerequisite infrastructure"
docker compose up -d --build postgres kafka connect >/dev/null

if ! wait_for_postgres; then
  log "Postgres did not become ready in time"
  docker compose logs --tail=120 postgres || true
  exit 1
fi

log "Ensuring orchestrator DB role/database"
if ! in_postgres psql -U postgres -d postgres -tAc "SELECT 1 FROM pg_roles WHERE rolname = 'orchestrator'" | grep -q 1; then
  in_postgres psql -U postgres -d postgres -v ON_ERROR_STOP=1 -c \
    "CREATE ROLE orchestrator LOGIN PASSWORD 'orchestrator';" >/dev/null
fi
if ! in_postgres psql -U postgres -d postgres -tAc "SELECT 1 FROM pg_database WHERE datname = 'orchestrator'" | grep -q 1; then
  in_postgres psql -U postgres -d postgres -v ON_ERROR_STOP=1 -c \
    "CREATE DATABASE orchestrator OWNER orchestrator;" >/dev/null
fi

log "Ensuring wagering DB role/database"
if ! in_postgres psql -U postgres -d postgres -tAc "SELECT 1 FROM pg_roles WHERE rolname = 'wagering'" | grep -q 1; then
  in_postgres psql -U postgres -d postgres -v ON_ERROR_STOP=1 -c \
    "CREATE ROLE wagering LOGIN PASSWORD 'password';" >/dev/null
fi
if ! in_postgres psql -U postgres -d postgres -tAc "SELECT 1 FROM pg_database WHERE datname = 'wagering'" | grep -q 1; then
  in_postgres psql -U postgres -d postgres -v ON_ERROR_STOP=1 -c \
    "CREATE DATABASE wagering OWNER wagering;" >/dev/null
fi

log "Starting orchestrator runtime"
docker compose up -d --build orchestrator-service wagering-service >/dev/null

if ! wait_for_http "${CONNECT_URL}/connectors"; then
  log "Kafka Connect endpoint did not become ready in time"
  docker compose logs --tail=120 connect || true
  exit 1
fi

log "Ensuring required topics"
for topic in zero.wagering.evt.v1 zero.settlement.evt.v1 zero.orchestrator.evt.v1 zero.pool.cmd.v1; do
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

if ! wait_for_http "http://localhost:8081/actuator/health"; then
  log "Wagering health endpoint did not become ready in time"
  docker compose logs --tail=120 wagering-service || true
  exit 1
fi

if ! wait_for_table "orchestrator" "outbox_event"; then
  log "orchestrator.outbox_event table was not created in time"
  exit 1
fi

if ! wait_for_table "wagering" "outbox_event"; then
  log "wagering.outbox_event table was not created in time"
  exit 1
fi

if ! wait_pre_connector_capacity; then
  exit 1
fi

log "Registering orchestrator outbox connector"
CONNECTOR_FILE="./ops/debezium/connectors/orchestrator-outbox.json" ./ops/debezium/scripts/register-wallet-connector.sh >/dev/null
if ! wait_for_connector "./ops/debezium/connectors/orchestrator-outbox.json"; then
  log "Orchestrator outbox connector did not become RUNNING in time"
  CONNECTOR_FILE="./ops/debezium/connectors/orchestrator-outbox.json" ./ops/debezium/scripts/status-wallet-connector.sh || true
  exit 1
fi

log "Registering wagering outbox connector"
CONNECTOR_FILE="./ops/debezium/connectors/wagering-outbox.json" ./ops/debezium/scripts/register-wallet-connector.sh >/dev/null
if ! wait_for_connector "./ops/debezium/connectors/wagering-outbox.json"; then
  log "Wagering outbox connector did not become RUNNING in time"
  CONNECTOR_FILE="./ops/debezium/connectors/wagering-outbox.json" ./ops/debezium/scripts/status-wallet-connector.sh || true
  exit 1
fi

workflow_id="$(cat /proc/sys/kernel/random/uuid)"
bet_id="bet-roll-runtime-1"
occurred_at="$(date -u +%Y-%m-%dT%H:%M:%SZ)"
pool_leg_1="pool-roll-runtime-1"
pool_leg_2="pool-roll-runtime-2"
account_id="account-roll-runtime-1"
channel="WEB"
currency="HKD"

roll_bet_placed_json="$(cat <<JSON
{"eventId":"$(cat /proc/sys/kernel/random/uuid)","eventType":"roll-bet.placed.v1","eventVersion":"v1","occurredAt":"${occurred_at}","producedAt":"${occurred_at}","source":"wagering-service","correlationId":"${workflow_id}","partitionKey":"${workflow_id}","payload":{"rollBetId":"${workflow_id}","betId":"${bet_id}","accountId":"${account_id}","channel":"${channel}","currency":"${currency}","selectionFormat":"SIMPLE","placeMasks":[1],"lineCount":1,"totalLegs":2,"legs":[{"legNumber":1,"poolId":"${pool_leg_1}"},{"legNumber":2,"poolId":"${pool_leg_2}"}],"initialStake":{"units":10,"nanos":0,"currencyCode":"${currency}"}}}
JSON
)"

leg_settled_json="$(cat <<JSON
{"eventId":"$(cat /proc/sys/kernel/random/uuid)","eventType":"leg.settled.v1","eventVersion":"v1","occurredAt":"${occurred_at}","producedAt":"${occurred_at}","source":"settlement-service","correlationId":"${workflow_id}","partitionKey":"${workflow_id}","payload":{"workflowId":"${workflow_id}","betId":"${bet_id}","ticketId":"ticket-roll-runtime-1","poolId":"${pool_leg_1}","raceId":"race-roll-runtime-1","legNumber":1,"outcome":"WIN","carryForwardAmount":10.0,"payoutAmount":0.0,"refundAmount":0.0,"currency":"${currency}","finalLeg":false,"settledAt":"${occurred_at}","remarks":"runtime-proof"}}
JSON
)"

log "Publishing roll-bet.placed.v1"
printf '%s\n' "${workflow_id}:${roll_bet_placed_json}" | in_kafka /opt/kafka/bin/kafka-console-producer.sh \
  --bootstrap-server kafka:9092 \
  --property parse.key=true \
  --property key.separator=: \
  --topic zero.wagering.evt.v1 >/dev/null

if ! wait_for_workflow "${workflow_id}"; then
  log "Workflow ${workflow_id} was not created in time after roll-bet.placed"
  docker compose logs --tail=120 orchestrator-service || true
  exit 1
fi

log "Publishing leg.settled.v1"
printf '%s\n' "${workflow_id}:${leg_settled_json}" | in_kafka /opt/kafka/bin/kafka-console-producer.sh \
  --bootstrap-server kafka:9092 \
  --property parse.key=true \
  --property key.separator=: \
  --topic zero.settlement.evt.v1 >/dev/null

sleep 3

log "Collecting orchestrator events"
consume_topic_snapshot "zero.orchestrator.evt.v1" 50 "${EVENT_LOG}"

if ! grep -q '"eventType":"roll-bet.continued.v1"' "${EVENT_LOG}"; then
  log "Missing roll-bet.continued.v1 in ${EVENT_LOG}"
  exit 1
fi

if ! grep "\"rollBetId\":\"${workflow_id}\"" "${EVENT_LOG}" | grep -q "\"toLeg\":2"; then
  log "Missing continued event for toLeg=2 in ${EVENT_LOG}"
  exit 1
fi

if ! grep -q "\"rollBetId\":\"${workflow_id}\"" "${EVENT_LOG}"; then
  log "Missing workflow correlation in orchestrator events"
  exit 1
fi

log "Collecting wagering events"
consume_topic_snapshot "zero.wagering.evt.v1" 200 "${WAGERING_EVENT_LOG}"

if ! grep -q '"eventType":"betting.bet.placed.v1"' "${WAGERING_EVENT_LOG}"; then
  log "Missing betting.bet.placed.v1 in ${WAGERING_EVENT_LOG}"
  exit 1
fi

if ! grep -q "\"correlationId\":\"${workflow_id}\"" "${WAGERING_EVENT_LOG}"; then
  log "Missing workflow correlation in wagering events"
  exit 1
fi

if ! grep -q "\"poolId\":\"${pool_leg_2}\"" "${WAGERING_EVENT_LOG}"; then
  log "Missing next-leg poolId ${pool_leg_2} in wagering events"
  exit 1
fi

if ! grep -q '"legNumber":"2"' "${WAGERING_EVENT_LOG}"; then
  log "Missing legNumber=2 metadata in wagering events"
  exit 1
fi

log "Collecting pool command events"
consume_topic_snapshot "zero.pool.cmd.v1" 200 "${POOL_COMMAND_LOG}"

if ! grep -q '"eventType":"pool.register.requested.v1"' "${POOL_COMMAND_LOG}"; then
  log "Missing pool.register.requested.v1 in ${POOL_COMMAND_LOG}"
  exit 1
fi

if ! grep -q "\"correlationId\":\"${workflow_id}\"" "${POOL_COMMAND_LOG}"; then
  log "Missing workflow correlation in pool commands"
  exit 1
fi

if ! grep -q "\"poolId\":\"${pool_leg_2}\"" "${POOL_COMMAND_LOG}"; then
  log "Missing next-leg poolId ${pool_leg_2} in pool commands"
  exit 1
fi

log "Querying workflow status"
curl -fsS "${WORKFLOW_API_URL}/api/v1/workflows/${workflow_id}" >"${WORKFLOW_JSON}"
if ! python3 - "${WORKFLOW_JSON}" <<'PY'
import json
import sys
with open(sys.argv[1], "r", encoding="utf-8") as fh:
    data = json.load(fh)
sys.exit(0 if data.get("status") == "WAITING_NEXT_LEG" else 1)
PY
then
  log "Workflow did not reach WAITING_NEXT_LEG state: $(cat "${WORKFLOW_JSON}")"
  exit 1
fi

log "SUCCESS"
log "workflowId=${workflow_id}"
log "events=${EVENT_LOG}"
log "wageringEvents=${WAGERING_EVENT_LOG}"
log "poolCommands=${POOL_COMMAND_LOG}"
log "workflow=${WORKFLOW_JSON}"
