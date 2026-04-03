#!/usr/bin/env bash

set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

SHOWCASE_CONNECT_TIMEOUT_SEC="${SHOWCASE_CONNECT_TIMEOUT_SEC:-120}"
SHOWCASE_CONNECTOR_TIMEOUT_SEC="${SHOWCASE_CONNECTOR_TIMEOUT_SEC:-120}"
SHOWCASE_SERVICE_HEALTH_TIMEOUT_SEC="${SHOWCASE_SERVICE_HEALTH_TIMEOUT_SEC:-180}"
SHOWCASE_POOL_REG_TIMEOUT_SEC="${SHOWCASE_POOL_REG_TIMEOUT_SEC:-120}"
SHOWCASE_SETTLEMENT_TIMEOUT_SEC="${SHOWCASE_SETTLEMENT_TIMEOUT_SEC:-180}"
SHOWCASE_PRE_CONNECTOR_PREFLIGHT_TIMEOUT_SEC="${SHOWCASE_PRE_CONNECTOR_PREFLIGHT_TIMEOUT_SEC:-90}"
SHOWCASE_POSTGRES_CONN_USAGE_MAX_PCT="${SHOWCASE_POSTGRES_CONN_USAGE_MAX_PCT:-85}"
SHOWCASE_CONNECT_RUNNING_TASKS_MAX="${SHOWCASE_CONNECT_RUNNING_TASKS_MAX:-32}"

RACE_ID="$(uuidgen | tr '[:upper:]' '[:lower:]')"
MEETING_ID="$(uuidgen | tr '[:upper:]' '[:lower:]')"
NOW_UTC="$(date -u +"%Y-%m-%dT%H:%M:%SZ")"

required_cmds=(docker uuidgen grep curl python3)
for cmd in "${required_cmds[@]}"; do
  if ! command -v "$cmd" >/dev/null 2>&1; then
    echo "Missing required command: $cmd" >&2
    exit 1
  fi
done

if docker compose version >/dev/null 2>&1; then
  DOCKER_COMPOSE=(docker compose)
elif command -v docker-compose >/dev/null 2>&1; then
  DOCKER_COMPOSE=(docker-compose)
else
  echo "Missing required command: docker compose or docker-compose" >&2
  exit 1
fi

curl_in_stack() {
  docker run --rm --network zero-system_default curlimages/curl:8.8.0 "$@"
}

compose() {
  "${DOCKER_COMPOSE[@]}" "$@"
}

wait_until() {
  local timeout_sec="$1"
  local interval_sec="$2"
  local success_message="$3"
  local timeout_message="$4"
  shift 4

  local start_ts
  local now_ts
  local elapsed
  start_ts="$(date +%s)"

  while true; do
    if "$@"; then
      now_ts="$(date +%s)"
      elapsed=$((now_ts - start_ts))
      echo "  - ${success_message} (${elapsed}s)"
      return 0
    fi

    now_ts="$(date +%s)"
    elapsed=$((now_ts - start_ts))
    if (( elapsed >= timeout_sec )); then
      echo "${timeout_message} after ${elapsed}s" >&2
      return 1
    fi
    sleep "$interval_sec"
  done
}

wait_connect() {
  wait_until \
    "$SHOWCASE_CONNECT_TIMEOUT_SEC" \
    2 \
    "kafka connect reachable" \
    "Kafka Connect readiness timeout: http://localhost:18083/connectors" \
    curl -fsS "http://localhost:18083/connectors" >/dev/null 2>&1
}

wait_health() {
  local name="$1"
  local url="$2"
  check_service_health() {
    curl_in_stack -fsS "$url" >/dev/null 2>&1
  }

  if ! wait_until \
    "$SHOWCASE_SERVICE_HEALTH_TIMEOUT_SEC" \
    2 \
    "$name healthy" \
    "Service health timeout: $name ($url)" \
    check_service_health; then
    exit 1
  fi
}

wait_connector() {
  local label="$1"
  local connector_file="$2"
  local connector_name=""
  local status_json=""
  local restarted_failed_task=0

  connector_name="$(
    python3 - "$connector_file" <<'PY'
import json
import sys
from pathlib import Path
data = json.loads(Path(sys.argv[1]).read_text(encoding="utf-8"))
print(data.get("name", ""))
PY
  )"

  check_connector_status() {
    if status_json="$(CONNECTOR_FILE="$connector_file" ./ops/debezium/scripts/status-wallet-connector.sh 2>/dev/null)"; then
      local state_rc=0
      if ! CONNECTOR_STATUS_JSON="$status_json" python3 - <<'PY'
import json
import os

data = json.loads(os.environ["CONNECTOR_STATUS_JSON"])
connector_state = data.get("connector", {}).get("state")
task_states = [task.get("state") for task in data.get("tasks", [])]
if connector_state != "RUNNING":
    if connector_state == "FAILED":
        raise SystemExit(2)
    raise SystemExit(1)
if not task_states:
    raise SystemExit(1)
if any(state == "FAILED" for state in task_states):
    raise SystemExit(2)
if any(state != "RUNNING" for state in task_states):
    raise SystemExit(1)
PY
      then
        state_rc=$?
        if [[ "$state_rc" -eq 2 && "$restarted_failed_task" -eq 0 && -n "$connector_name" ]]; then
          echo "[SHOWCASE] ${label} connector has FAILED task state; attempting one restart"
          if ! curl -fsS -X POST \
            "http://localhost:18083/connectors/${connector_name}/restart?includeTasks=true&onlyFailed=true" >/dev/null 2>&1; then
            compose exec -T connect curl -fsS -X POST \
              "http://localhost:8083/connectors/${connector_name}/restart?includeTasks=true&onlyFailed=true" >/dev/null 2>&1 || true
          fi
          restarted_failed_task=1
          sleep 3
        fi
        return 1
      fi
      printf '%s\n' "$status_json"
      return 0
    fi
    return 1
  }

  dump_connector_diagnostics() {
    echo "[SHOWCASE] Connector diagnostics for ${label}" >&2
    if [[ -n "$status_json" ]]; then
      echo "$status_json" >&2
    fi
    compose exec -T postgres psql -U postgres -d postgres -tAc \
      "select 'max=' || current_setting('max_connections') || ',active=' || count(*) from pg_stat_activity;" >&2 || true
    curl -fsS "http://localhost:18083/connectors" >&2 || true
  }

  if ! wait_until \
    "$SHOWCASE_CONNECTOR_TIMEOUT_SEC" \
    2 \
    "${label} connector RUNNING" \
    "${label} connector did not reach RUNNING with at least one RUNNING task" \
    check_connector_status; then
    dump_connector_diagnostics
    if [[ -n "$status_json" ]]; then
      printf '%s\n' "$status_json" >&2
    fi
    exit 1
  fi
}

wait_pre_connector_capacity() {
  check_postgres_connection_usage() {
    local usage_pct
    usage_pct="$(compose exec -T postgres psql -U postgres -d postgres -tAc \
      "with s as (select count(*)::float as active from pg_stat_activity),
            m as (select current_setting('max_connections')::float as max_conn)
       select ceil((s.active / nullif(m.max_conn, 0)) * 100)::int from s, m;" 2>/dev/null | tr -d '[:space:]')"
    [[ -n "$usage_pct" ]] || return 1
    (( usage_pct <= SHOWCASE_POSTGRES_CONN_USAGE_MAX_PCT ))
  }

  check_connect_task_capacity() {
    local running_tasks
    running_tasks="$(python3 - <<'PY'
import json
import subprocess

try:
    connectors = json.loads(subprocess.check_output(
        ["curl", "-fsS", "http://localhost:18083/connectors"], text=True
    ))
except Exception:
    raise SystemExit(1)

count = 0
for name in connectors:
    try:
        status = json.loads(subprocess.check_output(
            ["curl", "-fsS", f"http://localhost:18083/connectors/{name}/status"], text=True
        ))
    except Exception:
        raise SystemExit(1)
    for task in status.get("tasks", []):
        if task.get("state") == "RUNNING":
            count += 1
print(count)
PY
)"
    [[ -n "$running_tasks" ]] || return 1
    (( running_tasks <= SHOWCASE_CONNECT_RUNNING_TASKS_MAX ))
  }

  echo "[SHOWCASE] Preflight connector capacity checks..."
  wait_until \
    "$SHOWCASE_PRE_CONNECTOR_PREFLIGHT_TIMEOUT_SEC" \
    2 \
    "postgres connection usage <= ${SHOWCASE_POSTGRES_CONN_USAGE_MAX_PCT}%" \
    "Postgres connection usage remained above ${SHOWCASE_POSTGRES_CONN_USAGE_MAX_PCT}% before connector registration" \
    check_postgres_connection_usage || exit 1

  wait_until \
    "$SHOWCASE_PRE_CONNECTOR_PREFLIGHT_TIMEOUT_SEC" \
    2 \
    "connect running tasks <= ${SHOWCASE_CONNECT_RUNNING_TASKS_MAX}" \
    "Kafka Connect running tasks remained above ${SHOWCASE_CONNECT_RUNNING_TASKS_MAX} before connector registration" \
    check_connect_task_capacity || exit 1
}

list_active_connector_files() {
  local mode="$1"
  MANIFEST_PATH="./ops/debezium/connectors/manifest.yaml" MANIFEST_MODE="$mode" python3 - <<'PY'
import os
from pathlib import Path

manifest_path = Path(os.environ["MANIFEST_PATH"])
mode = os.environ["MANIFEST_MODE"]

services = []
current = None
for raw_line in manifest_path.read_text(encoding="utf-8").splitlines():
    line = raw_line.rstrip()
    stripped = line.strip()
    if not stripped or stripped.startswith("#"):
        continue
    if stripped == "connectors:":
        continue
    if stripped.startswith("- service:"):
        current = {}
        services.append(current)
        current["service"] = stripped.split(":", 1)[1].strip()
        continue
    if current is None or not line.startswith("    ") or ":" not in stripped:
        continue
    key, value = stripped.split(":", 1)
    current[key.strip()] = value.strip()

flag_name = "activeInInt001" if mode == "int001" else "activeInLocalRuntime"
for item in services:
    if item.get(flag_name, "false").lower() != "true":
        continue
    connector = item.get("connectorFile", "")
    if connector and connector.lower() != "null":
        print(connector)
PY
}

mask_for() {
  local runner="$1"
  echo $((1 << (runner - 1)))
}

union_mask() {
  local mask=0
  local runner
  for runner in "$@"; do
    mask=$((mask | (1 << (runner - 1))))
  done
  echo "$mask"
}

selection_key_for() {
  local pool_type="$1"
  local display="$2"
  case "$pool_type" in
    WIN|PLACE|TIERCE|QUARTET)
      echo "$display"
      ;;
    FORECAST|PLACE_FORECAST|TRIO)
      DISPLAY="$display" python3 - <<'PY'
import os
parts = [int(item) for item in os.environ["DISPLAY"].split("-") if item]
print("-".join(str(value) for value in sorted(parts)))
PY
      ;;
    *)
      echo "$display"
      ;;
  esac
}

selection_payload() {
  local pool_type="$1"
  local display="$2"
  local selection_key="$3"
  POOL_TYPE="$pool_type" DISPLAY="$display" SELECTION_KEY="$selection_key" python3 - <<'PY'
import json
import os

pool_type = os.environ["POOL_TYPE"]
display = os.environ["DISPLAY"]
selection_key = os.environ["SELECTION_KEY"]
parts = [int(item) for item in display.split("-") if item]

def mask_for(runner: int) -> int:
    return 1 << (runner - 1)

payload = {
    "poolType": pool_type,
    "selectionFormat": "SIMPLE",
    "lineCount": 1,
    "metadata": {
        "selectionKey": selection_key,
        "combination": selection_key,
    },
}

if pool_type in {"WIN", "PLACE"}:
    payload["placeMasks"] = [mask_for(parts[0])]
    payload["metadata"]["runner"] = str(parts[0])
elif pool_type in {"FORECAST", "TIERCE", "QUARTET"}:
    payload["placeMasks"] = [mask_for(part) for part in parts]
else:
    mask = 0
    for part in parts:
        mask |= mask_for(part)
    payload["placeMasks"] = [mask]

print(json.dumps(payload, separators=(",", ":")))
PY
}

place_ticket() {
  local account_id="$1"
  local ticket_id="$2"
  local request_id="$3"
  local bet_id="$4"
  local pool_id="$5"
  local pool_type="$6"
  local display="$7"
  local stake="$8"

  local selection_key
  local selection_json
  selection_key="$(selection_key_for "$pool_type" "$display")"
  selection_json="$(selection_payload "$pool_type" "$display" "$selection_key")"

  ACCOUNT_ID="$account_id" \
  TICKET_ID="$ticket_id" \
  REQUEST_ID="$request_id" \
  BET_ID="$bet_id" \
  POOL_ID="$pool_id" \
  STAKE="$stake" \
  SELECTION_JSON="$selection_json" \
  python3 - <<'PY' >/tmp/showcase-place-ticket.json
import json
import os

stake = os.environ["STAKE"]
payload = {
    "ticketId": os.environ["TICKET_ID"],
    "requestId": os.environ["REQUEST_ID"],
    "correlationId": os.environ["REQUEST_ID"],
    "accountId": os.environ["ACCOUNT_ID"],
    "channel": "ONLINE",
    "currency": "HKD",
    "bets": [
        {
            "betId": os.environ["BET_ID"],
            "poolId": os.environ["POOL_ID"],
            "betUnit": 1.0,
            "baseStake": float(stake),
            "combinationsCount": 1,
            "totalStake": float(stake),
            "selection": json.loads(os.environ["SELECTION_JSON"]),
        }
    ],
}
print(json.dumps(payload, separators=(",", ":")))
PY

  local request_body
  request_body="$(cat /tmp/showcase-place-ticket.json)"
  local response_file
  response_file="/tmp/showcase-place-ticket-response-${request_id}.json"
  if ! curl_in_stack -sS -o "$response_file" -w "%{http_code}" -X POST \
    "http://wagering-service:8080/api/v1/wagering/tickets" \
    -H "Content-Type: application/json" \
    -d "$request_body" >/tmp/showcase-place-ticket-status.txt; then
    echo "[SHOWCASE] Ticket placement transport failed for ${request_id}" >&2
    cat "$response_file" >&2 || true
    return 1
  fi
  local http_status
  http_status="$(cat /tmp/showcase-place-ticket-status.txt)"
  if [[ "$http_status" != "201" ]]; then
    echo "[SHOWCASE] Ticket placement failed for ${request_id} with HTTP ${http_status}" >&2
    cat "$response_file" >&2 || true
    return 1
  fi
}

wait_all_pool_registrations() {
  check_pool_registrations() {
    local expected="$1"
    local count
    count="$(compose exec -T postgres psql -U postgres -d pool_service -tAc \
      "select count(*) from pool_odds_projection where pool_id = any(string_to_array('$SHOWCASE_POOL_IDS', ','))")"
    [[ "${count//[[:space:]]/}" == "$expected" ]]
  }

  local expected_count="$1"
  if ! wait_until \
    "$SHOWCASE_POOL_REG_TIMEOUT_SEC" \
    2 \
    "all pool registrations observed" \
    "Pool registrations not observed for all showcase pools" \
    check_pool_registrations "$expected_count"; then
    exit 1
  fi
}

wait_settlement_projection() {
  local pool_id="$1"
  local output_file="$2"

  check_settlement_projection() {
    curl_in_stack -fsS "http://settlement-service:8080/api/v1/settlements/pools/$pool_id" >"$output_file" 2>/dev/null
  }

  if ! wait_until \
    "$SHOWCASE_SETTLEMENT_TIMEOUT_SEC" \
    2 \
    "settlement projection observed for $pool_id" \
    "Settlement not observed for pool $pool_id" \
    check_settlement_projection; then
    exit 1
  fi
}

PRODUCT_ROWS=(
  "WIN|WIN|WIN|1|5|5|30"
  "PLA|PLACE|PLA|3|5|5|30"
  "FCT|FORECAST|FCT|1-2|1-4|2|30"
  "PFT|PLACE_FORECAST|PFT|1-3|1-5|2|30"
  "TCE|TIERCE|TCE|1-2-3|1-3-2|2|30"
  "TRO|TRIO|TRI|1-2-3|1-2-5|2|30"
  "QTT|QUARTET|QTT|1-2-3-4|1-2-4-3|2|30"
)

declare -A POOL_IDS
declare -A WINNER_ACCOUNT_IDS
declare -A LOSER_ACCOUNT_IDS
declare -A WINNER_WALLET_IDS
declare -A LOSER_WALLET_IDS
declare -A WINNER_BET_IDS
declare -A LOSER_BET_IDS
declare -A WINNER_TICKET_IDS
declare -A LOSER_TICKET_IDS
declare -A WINNER_REQUEST_IDS
declare -A LOSER_REQUEST_IDS
declare -A WINNER_SELECTIONS
declare -A LOSER_SELECTIONS
declare -A POOL_TYPES
declare -A POOL_CODES
declare -A WINNER_STAKES
declare -A LOSER_STAKES

for row in "${PRODUCT_ROWS[@]}"; do
  IFS='|' read -r label pool_type pool_code winner_selection loser_selection winner_stake loser_stake <<<"$row"
  POOL_IDS["$label"]="$(uuidgen | tr '[:upper:]' '[:lower:]')"
  POOL_TYPES["$label"]="$pool_type"
  POOL_CODES["$label"]="$pool_code"
  WINNER_ACCOUNT_IDS["$label"]="acct-showcase-${label,,}-winner"
  LOSER_ACCOUNT_IDS["$label"]="acct-showcase-${label,,}-loser"
  WINNER_WALLET_IDS["$label"]="${WINNER_ACCOUNT_IDS[$label]}"
  LOSER_WALLET_IDS["$label"]="${LOSER_ACCOUNT_IDS[$label]}"
  WINNER_BET_IDS["$label"]="bet-showcase-${label,,}-winner"
  LOSER_BET_IDS["$label"]="bet-showcase-${label,,}-loser"
  WINNER_TICKET_IDS["$label"]="ticket-showcase-${label,,}-winner"
  LOSER_TICKET_IDS["$label"]="ticket-showcase-${label,,}-loser"
  WINNER_REQUEST_IDS["$label"]="req-showcase-${label,,}-winner"
  LOSER_REQUEST_IDS["$label"]="req-showcase-${label,,}-loser"
  WINNER_SELECTIONS["$label"]="$winner_selection"
  LOSER_SELECTIONS["$label"]="$loser_selection"
  WINNER_STAKES["$label"]="$winner_stake"
  LOSER_STAKES["$label"]="$loser_stake"
done

SHOWCASE_POOL_IDS="$(
  {
    for row in "${PRODUCT_ROWS[@]}"; do
      IFS='|' read -r label _ <<<"$row"
      printf '%s\n' "${POOL_IDS[$label]}"
    done
  } | paste -sd, -
)"
export SHOWCASE_POOL_IDS

echo "[SHOWCASE] Resetting local compose state..."
compose down -v --remove-orphans >/dev/null 2>&1 || true

echo "[SHOWCASE] Starting minimum infra..."
compose up -d postgres kafka connect
rm -f /tmp/showcase-*.json

echo "[SHOWCASE] Waiting for Kafka Connect..."
wait_connect

echo "[SHOWCASE] Ensuring canonical topics exist..."
for topic in \
  zero.event.evt.v1 \
  zero.event.evt.v1.dlq \
  zero.wagering.cmd.v1 \
  zero.wagering.cmd.v1.dlq \
  zero.wagering.evt.v1 \
  zero.wagering.evt.v1.dlq \
  zero.pool.cmd.v1 \
  zero.pool.cmd.v1.dlq \
  zero.pool.evt.v1 \
  zero.pool.evt.v1.dlq \
  zero.wallet.cmd.v1 \
  zero.wallet.cmd.v1.dlq \
  zero.wallet.evt.v1 \
  zero.wallet.evt.v1.dlq \
  zero.dividend.evt.v1 \
  zero.dividend.evt.v1.dlq \
  zero.settlement.evt.v1 \
  zero.settlement.evt.v1.dlq \
  zero.ticket.evt.v1 \
  zero.ticket.evt.v1.dlq; do
  compose exec -T kafka /opt/kafka/bin/kafka-topics.sh \
    --bootstrap-server kafka:9092 \
    --create \
    --if-not-exists \
    --topic "$topic" \
    --partitions 3 \
    --replication-factor 1 >/dev/null
done

echo "[SHOWCASE] Building minimum services..."
for service in event-service wallet-service wagering-service pool-service dividend-service settlement-service; do
  compose build "$service"
done

echo "[SHOWCASE] Starting minimum services..."
compose up -d event-service wallet-service wagering-service pool-service dividend-service settlement-service

echo "[SHOWCASE] Waiting for service health endpoints..."
wait_health "event-service" "http://event-service:8080/actuator/health"
wait_health "wallet-service" "http://wallet-service:8080/actuator/health"
wait_health "wagering-service" "http://wagering-service:8080/actuator/health"
wait_health "pool-service" "http://pool-service:8080/actuator/health"
wait_health "dividend-service" "http://dividend-service:8080/actuator/health"
wait_health "settlement-service" "http://settlement-service:8080/actuator/health"

wait_pre_connector_capacity

mapfile -t active_connector_files < <(list_active_connector_files int001)

for connector_file in "${active_connector_files[@]}"; do
  connector_name="$(python3 - "$connector_file" <<'PY'
import json
import sys
from pathlib import Path

data = json.loads(Path(sys.argv[1]).read_text(encoding="utf-8"))
print(data["name"])
PY
)"
  echo "[SHOWCASE] Registering ${connector_name}..."
  CONNECTOR_FILE="$connector_file" ./ops/debezium/scripts/register-wallet-connector.sh
done

for connector_file in "${active_connector_files[@]}"; do
  connector_name="$(python3 - "$connector_file" <<'PY'
import json
import sys
from pathlib import Path

data = json.loads(Path(sys.argv[1]).read_text(encoding="utf-8"))
print(data["name"])
PY
)"
  echo "[SHOWCASE] Waiting for ${connector_name} task..."
  wait_connector "$connector_name" "$connector_file"
done

echo "[SHOWCASE] Seeding showcase wallets..."
for row in "${PRODUCT_ROWS[@]}"; do
  IFS='|' read -r label _ <<<"$row"
  for wallet_id in "${WINNER_WALLET_IDS[$label]}" "${LOSER_WALLET_IDS[$label]}"; do
    account_id="$wallet_id"
    compose exec -T postgres psql -U postgres -d wallet_service -v ON_ERROR_STOP=1 -c \
      "INSERT INTO wallet (wallet_id, account_id, currency, balance)
       VALUES ('$wallet_id', '$account_id', 'HKD', 100.00)
       ON CONFLICT (wallet_id) DO NOTHING;" >/dev/null
  done
done

echo "[SHOWCASE] Creating race..."
env_vars=("PRODUCT_ROWS=$(printf '%s\n' "${PRODUCT_ROWS[@]}")" "RACE_ID=$RACE_ID" "MEETING_ID=$MEETING_ID" "NOW_UTC=$NOW_UTC")
for row in "${PRODUCT_ROWS[@]}"; do
  IFS='|' read -r label _ <<<"$row"
  env_vars+=("POOL_ID_${label}=${POOL_IDS[$label]}")
done

env "${env_vars[@]}" python3 - <<'PY' >/tmp/showcase-race-create.json
import json
import os

rows = os.environ["PRODUCT_ROWS"].splitlines()
pools = []
for row in rows:
    if not row.strip():
        continue
    label, _pool_type, pool_code, *_rest = row.split("|")
    pools.append({
        "poolId": os.environ[f"POOL_ID_{label}"],
        "poolCode": pool_code,
    })

payload = {
    "raceId": os.environ["RACE_ID"],
    "meetingId": os.environ["MEETING_ID"],
    "raceNumber": 1,
    "scheduledStartTime": os.environ["NOW_UTC"],
    "meetingName": "MVP Showcase Meeting",
    "venue": "MVP Showcase Venue",
    "pools": pools,
}
print(json.dumps(payload, separators=(",", ":")))
PY

race_create_body="$(cat /tmp/showcase-race-create.json)"
curl_in_stack -fsS -X POST "http://event-service:8080/api/v1/races" \
  -H "Content-Type: application/json" \
  -d "$race_create_body" >/tmp/showcase-race.json

echo "[SHOWCASE] Opening race..."
curl_in_stack -fsS -X POST "http://event-service:8080/api/v1/races/$RACE_ID/open" \
  -H "Content-Type: application/json" \
  -d "{\"occurredAt\":\"$NOW_UTC\"}" >/dev/null

echo "[SHOWCASE] Creating and activating showcase pools..."
for row in "${PRODUCT_ROWS[@]}"; do
  IFS='|' read -r label pool_type _pool_code _winner _loser _winner_stake _loser_stake <<<"$row"
  pool_id="${POOL_IDS[$label]}"
  curl_in_stack -fsS -X POST "http://pool-service:8080/api/v1/pools" \
    -H "Content-Type: application/json" \
    -d "{
      \"poolId\":\"$pool_id\",
      \"raceId\":\"$RACE_ID\",
      \"poolType\":\"$pool_type\",
      \"commissionRate\":0.0,
      \"minimumStake\":1.0,
      \"currency\":\"HKD\"
    }" >/dev/null

  curl_in_stack -fsS -X PATCH "http://pool-service:8080/api/v1/pools/$pool_id/status" \
    -H "Content-Type: application/json" \
    -d "{\"status\":\"ACTIVE\"}" >/dev/null
done

echo "[SHOWCASE] Placing winner and loser bets for each product..."
for row in "${PRODUCT_ROWS[@]}"; do
  IFS='|' read -r label pool_type _pool_code winner_selection loser_selection winner_stake loser_stake <<<"$row"
  place_ticket \
    "${WINNER_ACCOUNT_IDS[$label]}" \
    "${WINNER_TICKET_IDS[$label]}" \
    "${WINNER_REQUEST_IDS[$label]}" \
    "${WINNER_BET_IDS[$label]}" \
    "${POOL_IDS[$label]}" \
    "$pool_type" \
    "$winner_selection" \
    "$winner_stake"

  place_ticket \
    "${LOSER_ACCOUNT_IDS[$label]}" \
    "${LOSER_TICKET_IDS[$label]}" \
    "${LOSER_REQUEST_IDS[$label]}" \
    "${LOSER_BET_IDS[$label]}" \
    "${POOL_IDS[$label]}" \
    "$pool_type" \
    "$loser_selection" \
    "$loser_stake"
done

echo "[SHOWCASE] Waiting for pool registrations..."
wait_all_pool_registrations "${#PRODUCT_ROWS[@]}"

echo "[SHOWCASE] Closing race and publishing result..."
curl_in_stack -fsS -X POST "http://event-service:8080/api/v1/races/$RACE_ID/close" \
  -H "Content-Type: application/json" \
  -d "{\"occurredAt\":\"$NOW_UTC\"}" >/dev/null

curl_in_stack -fsS -X POST "http://event-service:8080/api/v1/races/$RACE_ID/result" \
  -H "Content-Type: application/json" \
  -d "{
    \"officialOutcome\":\"1-2-3-4\",
    \"publishedAt\":\"$NOW_UTC\",
    \"sourceSystem\":\"SHOWCASE-008\",
    \"remarks\":\"seven product showcase\"
  }" >/dev/null

echo "[SHOWCASE] Waiting for settlement projections..."
for row in "${PRODUCT_ROWS[@]}"; do
  IFS='|' read -r label _ <<<"$row"
  wait_settlement_projection "${POOL_IDS[$label]}" "/tmp/showcase-${label,,}-settlement.json"
done

echo "[SHOWCASE] Verifying settlement and wallet artifacts..."
for row in "${PRODUCT_ROWS[@]}"; do
  IFS='|' read -r label _pool_type _pool_code _winner_selection _loser_selection winner_stake _loser_stake <<<"$row"

  curl_in_stack -fsS "http://wallet-service:8080/api/v1/wallets/${WINNER_WALLET_IDS[$label]}" \
    -H "X-Account-Id: ${WINNER_ACCOUNT_IDS[$label]}" >/tmp/showcase-${label,,}-winner-wallet.json
  curl_in_stack -fsS "http://wallet-service:8080/api/v1/wallets/${LOSER_WALLET_IDS[$label]}" \
    -H "X-Account-Id: ${LOSER_ACCOUNT_IDS[$label]}" >/tmp/showcase-${label,,}-loser-wallet.json
  curl_in_stack -fsS "http://wagering-service:8080/api/v1/wagering/tickets/${WINNER_TICKET_IDS[$label]}" \
    >/tmp/showcase-${label,,}-winner-ticket.json

  LABEL="$label" \
  POOL_ID="${POOL_IDS[$label]}" \
  WINNER_BET_ID="${WINNER_BET_IDS[$label]}" \
  LOSER_BET_ID="${LOSER_BET_IDS[$label]}" \
  WINNER_TICKET_ID="${WINNER_TICKET_IDS[$label]}" \
  LOSER_TICKET_ID="${LOSER_TICKET_IDS[$label]}" \
  WINNER_BET_STAKE="$winner_stake" \
  python3 - <<'PY'
import json
import os
from pathlib import Path

label = os.environ["LABEL"].lower()
settlement = json.loads(Path(f"/tmp/showcase-{label}-settlement.json").read_text())
winner_wallet = json.loads(Path(f"/tmp/showcase-{label}-winner-wallet.json").read_text())
loser_wallet = json.loads(Path(f"/tmp/showcase-{label}-loser-wallet.json").read_text())
winner_ticket = json.loads(Path(f"/tmp/showcase-{label}-winner-ticket.json").read_text())

if settlement.get("poolId") != os.environ["POOL_ID"]:
    raise SystemExit(f"{label}: settlement pool mismatch")
if settlement.get("totalBets") != 2:
    raise SystemExit(f"{label}: expected 2 settled bets")

bets = settlement.get("bets") or []
winner = next((bet for bet in bets if bet.get("betId") == os.environ["WINNER_BET_ID"]), None)
loser = next((bet for bet in bets if bet.get("betId") == os.environ["LOSER_BET_ID"]), None)
if winner is None or loser is None:
    raise SystemExit(f"{label}: missing expected winner/loser bet entries")
if float(winner.get("payout") or 0) <= 0:
    raise SystemExit(f"{label}: winner payout must be positive")
if (loser.get("status") or "").upper() not in {"LOST", "LOSE"}:
    raise SystemExit(f"{label}: loser status must be LOST/LOSE")
if float(loser.get("payout") or 0) != 0:
    raise SystemExit(f"{label}: loser payout must be zero")

winner_transactions = winner_wallet.get("transactions") or []
loser_transactions = loser_wallet.get("transactions") or []

winner_debit = next((txn for txn in winner_transactions if txn.get("type") == "DEBIT" and txn.get("referenceId") == os.environ["WINNER_TICKET_ID"]), None)
winner_payout = next((txn for txn in winner_transactions if txn.get("type") in {"CREDIT", "PAYOUT"} and txn.get("referenceId") == os.environ["WINNER_BET_ID"]), None)
loser_debit = next((txn for txn in loser_transactions if txn.get("type") == "DEBIT" and txn.get("referenceId") == os.environ["LOSER_TICKET_ID"]), None)
loser_payout = next((txn for txn in loser_transactions if txn.get("type") in {"CREDIT", "PAYOUT"} and txn.get("referenceId") == os.environ["LOSER_BET_ID"]), None)

if winner_debit is None or winner_payout is None:
    raise SystemExit(f"{label}: winner wallet debit/payout missing")
if float(winner_payout.get("amount") or 0) <= 0:
    raise SystemExit(f"{label}: winner wallet payout must be positive")
if loser_debit is None:
    raise SystemExit(f"{label}: loser wallet debit missing")
if loser_payout is not None:
    raise SystemExit(f"{label}: loser wallet should not receive payout")

accepted_bets = winner_ticket.get("acceptedBets") or []
if not any(bet.get("betId") == os.environ["WINNER_BET_ID"] for bet in accepted_bets):
    raise SystemExit(f"{label}: winner ticket does not expose accepted bet")
PY
done

echo
echo "[SHOWCASE] SUCCESS"
echo "raceId=$RACE_ID"
for row in "${PRODUCT_ROWS[@]}"; do
  IFS='|' read -r label _ <<<"$row"
  echo "${label,,}PoolId=${POOL_IDS[$label]}"
done
