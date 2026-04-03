#!/usr/bin/env bash

set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

NEG_CONNECT_TIMEOUT_SEC="${NEG_CONNECT_TIMEOUT_SEC:-120}"
NEG_CONNECTOR_TIMEOUT_SEC="${NEG_CONNECTOR_TIMEOUT_SEC:-120}"
NEG_SERVICE_HEALTH_TIMEOUT_SEC="${NEG_SERVICE_HEALTH_TIMEOUT_SEC:-180}"
NEG_EVENT_TIMEOUT_SEC="${NEG_EVENT_TIMEOUT_SEC:-120}"
NEG_PRE_CONNECTOR_PREFLIGHT_TIMEOUT_SEC="${NEG_PRE_CONNECTOR_PREFLIGHT_TIMEOUT_SEC:-90}"
NEG_POSTGRES_CONN_USAGE_MAX_PCT="${NEG_POSTGRES_CONN_USAGE_MAX_PCT:-85}"
NEG_CONNECT_RUNNING_TASKS_MAX="${NEG_CONNECT_RUNNING_TASKS_MAX:-32}"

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

compose() {
  "${DOCKER_COMPOSE[@]}" "$@"
}

curl_in_stack() {
  docker run --rm --network zero-system_default curlimages/curl:8.8.0 "$@"
}

wait_until() {
  local timeout_sec="$1"
  local interval_sec="$2"
  local success_message="$3"
  local timeout_message="$4"
  shift 4

  local start_ts now_ts elapsed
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
    "$NEG_CONNECT_TIMEOUT_SEC" \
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
    "$NEG_SERVICE_HEALTH_TIMEOUT_SEC" \
    2 \
    "$name healthy" \
    "Service health timeout: $name ($url)" \
    check_service_health; then
    exit 1
  fi
}

wait_connector() {
  local connector_file="$1"
  local connector_name
  connector_name="$(python3 - "$connector_file" <<'PY'
import json
import sys
from pathlib import Path

data = json.loads(Path(sys.argv[1]).read_text(encoding="utf-8"))
print(data["name"])
PY
)"
  local status_json=""
  local restarted_failed_task=0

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
        if [[ "$state_rc" -eq 2 && "$restarted_failed_task" -eq 0 ]]; then
          echo "[NEG] ${connector_name} has FAILED task state; attempting one restart"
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
    echo "[NEG] Connector diagnostics for ${connector_name}" >&2
    if [[ -n "$status_json" ]]; then
      echo "$status_json" >&2
    fi
    compose exec -T postgres psql -U postgres -d postgres -tAc \
      "select 'max=' || current_setting('max_connections') || ',active=' || count(*) from pg_stat_activity;" >&2 || true
    curl -fsS "http://localhost:18083/connectors" >&2 || true
  }

  echo "[NEG] Waiting for ${connector_name} task..."
  if ! wait_until \
    "$NEG_CONNECTOR_TIMEOUT_SEC" \
    2 \
    "${connector_name} connector RUNNING" \
    "${connector_name} connector did not reach RUNNING with at least one RUNNING task" \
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
    (( usage_pct <= NEG_POSTGRES_CONN_USAGE_MAX_PCT ))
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
    (( running_tasks <= NEG_CONNECT_RUNNING_TASKS_MAX ))
  }

  echo "[NEG] Preflight connector capacity checks..."
  wait_until \
    "$NEG_PRE_CONNECTOR_PREFLIGHT_TIMEOUT_SEC" \
    2 \
    "postgres connection usage <= ${NEG_POSTGRES_CONN_USAGE_MAX_PCT}%" \
    "Postgres connection usage remained above ${NEG_POSTGRES_CONN_USAGE_MAX_PCT}% before connector registration" \
    check_postgres_connection_usage || exit 1

  wait_until \
    "$NEG_PRE_CONNECTOR_PREFLIGHT_TIMEOUT_SEC" \
    2 \
    "connect running tasks <= ${NEG_CONNECT_RUNNING_TASKS_MAX}" \
    "Kafka Connect running tasks remained above ${NEG_CONNECT_RUNNING_TASKS_MAX} before connector registration" \
    check_connect_task_capacity || exit 1
}

seed_wallet() {
  local wallet_id="$1"
  local account_id="$2"
  compose exec -T postgres psql -U postgres -d wallet_service -v ON_ERROR_STOP=1 -c \
    "INSERT INTO wallet (wallet_id, account_id, currency, balance)
     VALUES ('$wallet_id', '$account_id', 'HKD', 100.00)
     ON CONFLICT (wallet_id) DO NOTHING;" >/dev/null
}

post_json() {
  local method="$1"
  local url="$2"
  local body="$3"
  local response_file="$4"

  if ! curl_in_stack -sS -o "$response_file" -w "%{http_code}" -X "$method" \
    "$url" \
    -H "Content-Type: application/json" \
    -d "$body" >/tmp/neg-http-status.txt; then
    echo "[NEG] HTTP transport failed for $method $url" >&2
    cat "$response_file" >&2 || true
    return 1
  fi

  local http_status
  http_status="$(cat /tmp/neg-http-status.txt)"
  if [[ "$http_status" != "200" && "$http_status" != "201" ]]; then
    echo "[NEG] HTTP ${method} ${url} failed with status ${http_status}" >&2
    cat "$response_file" >&2 || true
    return 1
  fi
}

create_race() {
  local race_id="$1"
  local meeting_id="$2"
  local response_file="$3"
  local body
  body="$(RACE_ID="$race_id" MEETING_ID="$meeting_id" python3 - <<'PY'
import json
import os

payload = {
    "raceId": os.environ["RACE_ID"],
    "meetingId": os.environ["MEETING_ID"],
    "raceNumber": 1,
    "scheduledStartTime": "2026-03-14T10:00:00Z",
    "status": "DRAFT",
}
print(json.dumps(payload, separators=(",", ":")))
PY
)"
  post_json "POST" "http://event-service:8080/api/v1/races" "$body" "$response_file"
}

open_race() {
  local race_id="$1"
  local response_file="$2"
  local body
  body="$(python3 - <<'PY'
import json
from datetime import datetime, timezone

payload = {
    "occurredAt": datetime.now(timezone.utc).replace(microsecond=0).isoformat().replace("+00:00", "Z"),
}
print(json.dumps(payload, separators=(",", ":")))
PY
)"
  post_json "POST" "http://event-service:8080/api/v1/races/${race_id}/open" "$body" "$response_file"
}

create_pool() {
  local pool_id="$1"
  local race_id="$2"
  local response_file="$3"
  local body
  body="$(POOL_ID="$pool_id" RACE_ID="$race_id" python3 - <<'PY'
import json
import os

payload = {
    "poolId": os.environ["POOL_ID"],
    "raceId": os.environ["RACE_ID"],
    "poolType": "WIN",
    "commissionRate": 0.17,
    "minimumStake": 1.0,
    "currency": "HKD",
}
print(json.dumps(payload, separators=(",", ":")))
PY
)"
  post_json "POST" "http://pool-service:8080/api/v1/pools" "$body" "$response_file"
}

update_pool_status() {
  local pool_id="$1"
  local status="$2"
  local response_file="$3"
  post_json "PATCH" "http://pool-service:8080/api/v1/pools/${pool_id}/status" "{\"status\":\"${status}\"}" "$response_file"
}

place_ticket() {
  local account_id="$1"
  local request_id="$2"
  local ticket_id="$3"
  local bet_id="$4"
  local pool_id="$5"
  local stake="$6"
  local response_file="$7"

  local body
  body="$(ACCOUNT_ID="$account_id" REQUEST_ID="$request_id" TICKET_ID="$ticket_id" BET_ID="$bet_id" POOL_ID="$pool_id" STAKE="$stake" python3 - <<'PY'
import json
import os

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
            "baseStake": float(os.environ["STAKE"]),
            "combinationsCount": 1,
            "totalStake": float(os.environ["STAKE"]),
            "selection": {
                "poolType": "WIN",
                "selectionFormat": "SIMPLE",
                "placeMasks": [1],
                "lineCount": 1,
                "metadata": {
                    "selectionKey": "1",
                    "combination": "1",
                    "runner": "1"
                }
            }
        }
    ]
}
print(json.dumps(payload, separators=(",", ":")))
PY
)"

  if ! curl_in_stack -sS -o "$response_file" -w "%{http_code}" -X POST \
    "http://wagering-service:8080/api/v1/wagering/tickets" \
    -H "Content-Type: application/json" \
    -d "$body" >/tmp/neg-ticket-status.txt; then
    echo "[NEG] Ticket placement transport failed for ${request_id}" >&2
    cat "$response_file" >&2 || true
    return 1
  fi

  local http_status
  http_status="$(cat /tmp/neg-ticket-status.txt)"
  if [[ "$http_status" != "201" ]]; then
    echo "[NEG] Ticket placement failed for ${request_id} with HTTP ${http_status}" >&2
    cat "$response_file" >&2 || true
    return 1
  fi
}

wait_ticket_status() {
  local request_id="$1"
  local expected_status="$2"
  local output_file="$3"

  check_ticket_status() {
    if ! curl_in_stack -fsS "http://wagering-service:8080/api/v1/wagering/tickets?requestId=${request_id}" >"$output_file" 2>/dev/null; then
      return 1
    fi
    EXPECTED_STATUS="$expected_status" python3 - "$output_file" <<'PY'
import json
import os
import sys

data = json.load(open(sys.argv[1], encoding="utf-8"))
if data.get("status") != os.environ["EXPECTED_STATUS"]:
    raise SystemExit(1)
PY
  }

  if ! wait_until \
    "$NEG_EVENT_TIMEOUT_SEC" \
    2 \
    "ticket ${request_id} reached ${expected_status}" \
    "Ticket ${request_id} did not reach ${expected_status}" \
    check_ticket_status; then
    exit 1
  fi
}

wait_wallet_transaction() {
  local wallet_id="$1"
  local account_id="$2"
  local txn_type="$3"
  local reference_id="$4"
  local output_file="$5"

  check_wallet_transaction() {
    if ! curl_in_stack -fsS \
      -H "X-Account-Id: ${account_id}" \
      "http://wallet-service:8080/api/v1/wallets/${wallet_id}/transactions?size=50" >"$output_file" 2>/dev/null; then
      return 1
    fi
    EXPECTED_TYPE="$txn_type" EXPECTED_REFERENCE="$reference_id" python3 - "$output_file" <<'PY'
import json
import os
import sys

data = json.load(open(sys.argv[1], encoding="utf-8"))
expected_type = os.environ["EXPECTED_TYPE"]
expected_reference = os.environ["EXPECTED_REFERENCE"]
for txn in data.get("transactions", []):
    if txn.get("type") == expected_type and txn.get("referenceId") == expected_reference:
        raise SystemExit(0)
raise SystemExit(1)
PY
  }

  if ! wait_until \
    "$NEG_EVENT_TIMEOUT_SEC" \
    2 \
    "wallet ${wallet_id} recorded ${txn_type} ${reference_id}" \
    "Wallet ${wallet_id} did not record ${txn_type} ${reference_id}" \
    check_wallet_transaction; then
    exit 1
  fi
}

assert_wallet_balance() {
  local wallet_id="$1"
  local account_id="$2"
  local expected_balance="$3"
  local output_file="$4"
  curl_in_stack -fsS \
    -H "X-Account-Id: ${account_id}" \
    "http://wallet-service:8080/api/v1/wallets/${wallet_id}" >"$output_file"
  EXPECTED_BALANCE="$expected_balance" python3 - "$output_file" <<'PY'
import json
import os
import sys
from decimal import Decimal

data = json.load(open(sys.argv[1], encoding="utf-8"))
actual = Decimal(str(data.get("balance")))
expected = Decimal(os.environ["EXPECTED_BALANCE"])
if actual != expected:
    raise SystemExit(f"expected balance {expected} but found {actual}")
PY
}

assert_saga_reason() {
  local request_id="$1"
  local expected_reason="$2"
  local actual_reason
  actual_reason="$(compose exec -T postgres psql -U postgres -d wagering -tAc \
    "select failure_reason from wagering_bet_saga where request_id = '${request_id}' limit 1;")"
  actual_reason="${actual_reason//[[:space:]]/}"
  if [[ "$actual_reason" != "$expected_reason" ]]; then
    echo "[NEG] Expected saga reason ${expected_reason} for ${request_id} but found ${actual_reason:-<empty>}" >&2
    exit 1
  fi
}

assert_outbox_event() {
  local database="$1"
  local event_type="$2"
  local match_fragment="$3"
  local count
  count="$(compose exec -T postgres psql -U postgres -d "$database" -tAc \
    "select count(*) from outbox_event where event_type = '$event_type' and payload like '%${match_fragment//\'/''}%';")"
  if [[ "${count//[[:space:]]/}" == "0" ]]; then
    echo "[NEG] Missing outbox event ${event_type} in ${database} matching ${match_fragment}" >&2
    exit 1
  fi
}

assert_no_dlq_match() {
  local topic="$1"
  local match="$2"
  local output_file="$3"
  compose exec -T kafka /opt/kafka/bin/kafka-console-consumer.sh \
    --bootstrap-server kafka:9092 \
    --topic "$topic" \
    --from-beginning \
    --timeout-ms 2000 >"$output_file" 2>/dev/null || true
  if grep -Fq "$match" "$output_file"; then
    echo "[NEG] Found unexpected DLQ entry for ${match} in ${topic}" >&2
    exit 1
  fi
}

rebuild_minimum_services() {
  echo "[NEG] Building minimum services..."
  for service in event-service wallet-service wagering-service pool-service; do
    compose build "$service"
  done
}

start_minimum_stack() {
  echo "[NEG] Resetting local compose state..."
  compose down -v --remove-orphans >/dev/null 2>&1 || true

  echo "[NEG] Starting infra..."
  compose up -d postgres kafka connect

  echo "[NEG] Waiting for Kafka Connect..."
  wait_connect

  echo "[NEG] Ensuring canonical topics exist..."
  for topic in \
    zero.event.evt.v1 zero.event.evt.v1.dlq \
    zero.wagering.cmd.v1 zero.wagering.cmd.v1.dlq \
    zero.wagering.evt.v1 zero.wagering.evt.v1.dlq \
    zero.pool.cmd.v1 zero.pool.cmd.v1.dlq \
    zero.pool.evt.v1 zero.pool.evt.v1.dlq \
    zero.wallet.cmd.v1 zero.wallet.cmd.v1.dlq \
    zero.wallet.evt.v1 zero.wallet.evt.v1.dlq \
    zero.ticket.evt.v1 zero.ticket.evt.v1.dlq; do
    compose exec -T kafka /opt/kafka/bin/kafka-topics.sh \
      --bootstrap-server kafka:9092 \
      --create --if-not-exists --topic "$topic" \
      --partitions 3 --replication-factor 1 >/dev/null
  done

  rebuild_minimum_services

  echo "[NEG] Starting application services..."
  compose up -d event-service wallet-service wagering-service pool-service

  echo "[NEG] Waiting for service health endpoints..."
  wait_health "event-service" "http://event-service:8080/actuator/health"
  wait_health "wallet-service" "http://wallet-service:8080/actuator/health"
  wait_health "wagering-service" "http://wagering-service:8080/actuator/health"
  wait_health "pool-service" "http://pool-service:8080/actuator/health"

  wait_pre_connector_capacity

  local connector_files=(
    "./ops/debezium/connectors/event-outbox.json"
    "./ops/debezium/connectors/wallet-outbox.json"
    "./ops/debezium/connectors/wagering-outbox.json"
    "./ops/debezium/connectors/pool-outbox.json"
  )

  for connector_file in "${connector_files[@]}"; do
    connector_name="$(python3 - "$connector_file" <<'PY'
import json
import sys
from pathlib import Path

data = json.loads(Path(sys.argv[1]).read_text(encoding="utf-8"))
print(data["name"])
PY
)"
    echo "[NEG] Registering ${connector_name}..."
    CONNECTOR_FILE="$connector_file" ./ops/debezium/scripts/register-wallet-connector.sh
  done

  for connector_file in "${connector_files[@]}"; do
    wait_connector "$connector_file"
  done
}

run_rejected_after_close() {
  local race_id meeting_id pool_id account_id wallet_id request_id ticket_id bet_id
  race_id="$(uuidgen | tr '[:upper:]' '[:lower:]')"
  meeting_id="$(uuidgen | tr '[:upper:]' '[:lower:]')"
  pool_id="$(uuidgen | tr '[:upper:]' '[:lower:]')"
  account_id="acct-neg-close-1"
  wallet_id="$account_id"
  request_id="req-neg-close-1"
  ticket_id="ticket-neg-close-1"
  bet_id="bet-neg-close-1"
  local refund_reference="refund:${ticket_id}:${bet_id}"

  echo "[NEG] Scenario 1: rejected after close"
  seed_wallet "$wallet_id" "$account_id"
  create_race "$race_id" "$meeting_id" "/tmp/neg-race-create.json"
  open_race "$race_id" "/tmp/neg-race-open.json"
  create_pool "$pool_id" "$race_id" "/tmp/neg-pool-create.json"
  update_pool_status "$pool_id" "ACTIVE" "/tmp/neg-pool-status-active.json"

  compose stop pool-service >/dev/null
  place_ticket "$account_id" "$request_id" "$ticket_id" "$bet_id" "$pool_id" "5" "/tmp/neg-close-place-ticket.json"
  wait_wallet_transaction "$wallet_id" "$account_id" "DEBIT" "$ticket_id" "/tmp/neg-close-wallet-debit.json"

  compose exec -T postgres psql -U postgres -d pool_service -v ON_ERROR_STOP=1 -c \
    "update pool_definition set status = 'LOCKED' where pool_id = '${pool_id}';" >/dev/null

  compose start pool-service >/dev/null
  wait_health "pool-service" "http://pool-service:8080/actuator/health"

  wait_ticket_status "$request_id" "REJECTED" "/tmp/neg-close-ticket.json"
  assert_saga_reason "$request_id" "POOL_CLOSED"
  wait_wallet_transaction "$wallet_id" "$account_id" "REFUND" "$refund_reference" "/tmp/neg-close-wallet-refund.json"
  assert_wallet_balance "$wallet_id" "$account_id" "100.00" "/tmp/neg-close-wallet.json"

  assert_outbox_event "pool_service" "betting.bet.rejected.v1" "$request_id"
  assert_outbox_event "wagering" "account.wallet.refund-requested.v1" "$refund_reference"
  assert_outbox_event "wallet_service" "account.wallet.refunded.v1" "$refund_reference"
  assert_outbox_event "wagering" "wagering.ticket.updated.v1" "\"reasonCode\":\"POOL_CLOSED\""
  assert_no_dlq_match "zero.wallet.cmd.v1.dlq" "$request_id" "/tmp/neg-close-wallet-dlq.log"

  echo "  - rejected-after-close verified"
}

run_downstream_compensation() {
  local bogus_pool_id account_id wallet_id request_id ticket_id bet_id
  bogus_pool_id="$(uuidgen | tr '[:upper:]' '[:lower:]')"
  account_id="acct-neg-system-1"
  wallet_id="$account_id"
  request_id="req-neg-system-1"
  ticket_id="ticket-neg-system-1"
  bet_id="bet-neg-system-1"
  local refund_reference="refund:${ticket_id}:${bet_id}"

  echo "[NEG] Scenario 2: downstream failure compensation/refund"
  seed_wallet "$wallet_id" "$account_id"
  place_ticket "$account_id" "$request_id" "$ticket_id" "$bet_id" "$bogus_pool_id" "5" "/tmp/neg-system-place-ticket.json"

  wait_wallet_transaction "$wallet_id" "$account_id" "DEBIT" "$ticket_id" "/tmp/neg-system-wallet-debit.json"
  wait_ticket_status "$request_id" "REJECTED" "/tmp/neg-system-ticket.json"
  assert_saga_reason "$request_id" "SYSTEM_ERROR"
  wait_wallet_transaction "$wallet_id" "$account_id" "REFUND" "$refund_reference" "/tmp/neg-system-wallet-refund.json"
  assert_wallet_balance "$wallet_id" "$account_id" "100.00" "/tmp/neg-system-wallet.json"

  assert_outbox_event "pool_service" "betting.bet.rejected.v1" "\"reason\":\"SYSTEM_ERROR\""
  assert_outbox_event "wagering" "account.wallet.refund-requested.v1" "$refund_reference"
  assert_outbox_event "wallet_service" "account.wallet.refunded.v1" "$refund_reference"
  assert_outbox_event "wagering" "wagering.ticket.updated.v1" "\"reasonCode\":\"SYSTEM_ERROR\""
  assert_no_dlq_match "zero.wallet.cmd.v1.dlq" "$request_id" "/tmp/neg-system-wallet-dlq.log"

  echo "  - downstream compensation/refund verified"
}

main() {
  rm -f /tmp/neg-*.json /tmp/neg-*.log /tmp/neg-*.txt 2>/dev/null || true
  start_minimum_stack
  run_rejected_after_close
  run_downstream_compensation

  echo
  echo "[NEG] SUCCESS"
}

main "$@"
