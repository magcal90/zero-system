#!/usr/bin/env bash

set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

SCENARIO_SEED="${SCENARIO_SEED:-20260326}"
SCENARIO_BETS_PER_POOL="${SCENARIO_BETS_PER_POOL:-4}"
SCENARIO_RUNNER_COUNT="${SCENARIO_RUNNER_COUNT:-12}"
RANDOM_CONNECT_TIMEOUT_SEC="${RANDOM_CONNECT_TIMEOUT_SEC:-120}"
RANDOM_CONNECTOR_TIMEOUT_SEC="${RANDOM_CONNECTOR_TIMEOUT_SEC:-120}"
RANDOM_SERVICE_HEALTH_TIMEOUT_SEC="${RANDOM_SERVICE_HEALTH_TIMEOUT_SEC:-180}"
RANDOM_SETTLEMENT_TIMEOUT_SEC="${RANDOM_SETTLEMENT_TIMEOUT_SEC:-240}"
RANDOM_RESET_STACK="${RANDOM_RESET_STACK:-true}"
RANDOM_BUILD_SERVICES="${RANDOM_BUILD_SERVICES:-true}"
RANDOM_PRE_CONNECTOR_PREFLIGHT_TIMEOUT_SEC="${RANDOM_PRE_CONNECTOR_PREFLIGHT_TIMEOUT_SEC:-90}"
RANDOM_POSTGRES_CONN_USAGE_MAX_PCT="${RANDOM_POSTGRES_CONN_USAGE_MAX_PCT:-85}"
RANDOM_CONNECT_RUNNING_TASKS_MAX="${RANDOM_CONNECT_RUNNING_TASKS_MAX:-32}"

usage() {
  cat <<'EOF'
Usage: ./scripts/run_mvp_randomized_scenario.sh [options]

Options:
  --seed N                Deterministic RNG seed (default: 20260326)
  --bets-per-pool N       Number of bets per pool type (default: 4)
  --runner-count N        Runner universe size (default: 12)
  --no-reset              Do not reset docker compose stack
  --skip-build            Do not run docker compose build for services
  --help                  Show this help
EOF
}

while [[ $# -gt 0 ]]; do
  case "$1" in
    --seed)
      SCENARIO_SEED="$2"
      shift 2
      ;;
    --bets-per-pool)
      SCENARIO_BETS_PER_POOL="$2"
      shift 2
      ;;
    --runner-count)
      SCENARIO_RUNNER_COUNT="$2"
      shift 2
      ;;
    --no-reset)
      RANDOM_RESET_STACK="false"
      shift
      ;;
    --skip-build)
      RANDOM_BUILD_SERVICES="false"
      shift
      ;;
    --help)
      usage
      exit 0
      ;;
    *)
      echo "Unknown argument: $1" >&2
      usage >&2
      exit 1
      ;;
  esac
done

required_cmds=(docker curl python3)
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

wait_health() {
  local name="$1"
  local url="$2"
  check_service_health() {
    curl_in_stack -fsS "$url" >/dev/null 2>&1
  }

  wait_until \
    "$RANDOM_SERVICE_HEALTH_TIMEOUT_SEC" \
    2 \
    "$name healthy" \
    "Service health timeout: $name ($url)" \
    check_service_health
}

wait_connect() {
  wait_until \
    "$RANDOM_CONNECT_TIMEOUT_SEC" \
    2 \
    "kafka connect reachable" \
    "Kafka Connect readiness timeout: http://localhost:18083/connectors" \
    curl -fsS "http://localhost:18083/connectors" >/dev/null 2>&1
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
          echo "[MVP-RANDOM] ${label} connector has FAILED task state; attempting one restart"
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
    echo "[MVP-RANDOM] Connector diagnostics for ${label}" >&2
    if [[ -n "$status_json" ]]; then
      echo "$status_json" >&2
    fi
    compose exec -T postgres psql -U postgres -d postgres -tAc \
      "select 'max=' || current_setting('max_connections') || ',active=' || count(*) from pg_stat_activity;" >&2 || true
    curl -fsS "http://localhost:18083/connectors" >&2 || true
  }

  if ! wait_until \
    "$RANDOM_CONNECTOR_TIMEOUT_SEC" \
    2 \
    "${label} connector RUNNING" \
    "${label} connector did not reach RUNNING with at least one RUNNING task" \
    check_connector_status; then
    dump_connector_diagnostics
    [[ -n "$status_json" ]] && printf '%s\n' "$status_json" >&2
    return 1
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
    (( usage_pct <= RANDOM_POSTGRES_CONN_USAGE_MAX_PCT ))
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
    (( running_tasks <= RANDOM_CONNECT_RUNNING_TASKS_MAX ))
  }

  echo "[MVP-RANDOM] Preflight connector capacity checks..."
  wait_until \
    "$RANDOM_PRE_CONNECTOR_PREFLIGHT_TIMEOUT_SEC" \
    2 \
    "postgres connection usage <= ${RANDOM_POSTGRES_CONN_USAGE_MAX_PCT}%" \
    "Postgres connection usage remained above ${RANDOM_POSTGRES_CONN_USAGE_MAX_PCT}% before connector registration" \
    check_postgres_connection_usage

  wait_until \
    "$RANDOM_PRE_CONNECTOR_PREFLIGHT_TIMEOUT_SEC" \
    2 \
    "connect running tasks <= ${RANDOM_CONNECT_RUNNING_TASKS_MAX}" \
    "Kafka Connect running tasks remained above ${RANDOM_CONNECT_RUNNING_TASKS_MAX} before connector registration" \
    check_connect_task_capacity
}

list_active_connector_files() {
  MANIFEST_PATH="./ops/debezium/connectors/manifest.yaml" MANIFEST_MODE="int001" ACTIVE_SERVICES="event-service,wallet-service,wagering-service,pool-service,dividend-service,settlement-service" python3 - <<'PY'
import os
from pathlib import Path

manifest_path = Path(os.environ["MANIFEST_PATH"])
mode = os.environ["MANIFEST_MODE"]
active_services = {item.strip() for item in os.environ["ACTIVE_SERVICES"].split(",") if item.strip()}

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
    if item.get("service") not in active_services:
        continue
    if item.get(flag_name, "false").lower() != "true":
        continue
    connector = item.get("connectorFile", "")
    if connector and connector.lower() != "null":
        print(connector)
PY
}

wait_settlement_projection() {
  local pool_id="$1"
  local output_file="$2"
  check_settlement_projection() {
    curl_in_stack -fsS "http://settlement-service:8080/api/v1/settlements/pools/$pool_id" >"$output_file" 2>/dev/null
  }

  wait_until \
    "$RANDOM_SETTLEMENT_TIMEOUT_SEC" \
    2 \
    "settlement projection observed for $pool_id" \
    "Settlement not observed for pool $pool_id" \
    check_settlement_projection
}

ensure_topics() {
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
}

SCENARIO_JSON="/tmp/mvp-random-scenario.json"
python3 scripts/lib/mvp_random_scenario.py \
  --seed "$SCENARIO_SEED" \
  --bets-per-pool "$SCENARIO_BETS_PER_POOL" \
  --runner-count "$SCENARIO_RUNNER_COUNT" \
  --output "$SCENARIO_JSON"

echo "[MVP-RANDOM] Scenario generated at $SCENARIO_JSON"
echo "[MVP-RANDOM] seed=$SCENARIO_SEED betsPerPool=$SCENARIO_BETS_PER_POOL runnerCount=$SCENARIO_RUNNER_COUNT"

if [[ "$RANDOM_RESET_STACK" == "true" ]]; then
  echo "[MVP-RANDOM] Resetting local compose state..."
  compose down -v --remove-orphans >/dev/null 2>&1 || true
fi

echo "[MVP-RANDOM] Starting infrastructure..."
compose up -d postgres kafka connect

echo "[MVP-RANDOM] Waiting for Kafka Connect..."
wait_connect

echo "[MVP-RANDOM] Ensuring canonical topics..."
ensure_topics

if [[ "$RANDOM_BUILD_SERVICES" == "true" ]]; then
  echo "[MVP-RANDOM] Building services..."
  for service in event-service wallet-service wagering-service pool-service dividend-service settlement-service; do
    compose build "$service"
  done
fi

echo "[MVP-RANDOM] Starting services..."
compose up -d event-service wallet-service wagering-service pool-service dividend-service settlement-service

echo "[MVP-RANDOM] Waiting for service health..."
wait_health "event-service" "http://event-service:8080/actuator/health"
wait_health "wallet-service" "http://wallet-service:8080/actuator/health"
wait_health "wagering-service" "http://wagering-service:8080/actuator/health"
wait_health "pool-service" "http://pool-service:8080/actuator/health"
wait_health "dividend-service" "http://dividend-service:8080/actuator/health"
wait_health "settlement-service" "http://settlement-service:8080/actuator/health"

wait_pre_connector_capacity

mapfile -t active_connector_files < <(list_active_connector_files)
for connector_file in "${active_connector_files[@]}"; do
  connector_name="$(python3 - "$connector_file" <<'PY'
import json
import sys
from pathlib import Path
data = json.loads(Path(sys.argv[1]).read_text(encoding="utf-8"))
print(data["name"])
PY
)"
  echo "[MVP-RANDOM] Registering ${connector_name}..."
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
  echo "[MVP-RANDOM] Waiting for ${connector_name}..."
  wait_connector "$connector_name" "$connector_file"
done

echo "[MVP-RANDOM] Seeding wallets..."
python3 - "$SCENARIO_JSON" <<'PY' >/tmp/mvp-random-accounts.txt
import json
import sys
from pathlib import Path
scenario = json.loads(Path(sys.argv[1]).read_text(encoding="utf-8"))
required = {}
for account in scenario["accounts"]:
    required[account] = 0.0
for bet in scenario["bets"]:
    required[bet["accountId"]] = required.get(bet["accountId"], 0.0) + float(bet["stake"])
for account in scenario["accounts"]:
    # Keep deterministic, over-fund to avoid unrelated runtime failures from insufficient balance.
    funding = max(2000.0, required.get(account, 0.0) * 2.0)
    print(f"{account}\t{funding:.2f}")
PY
while IFS=$'\t' read -r account_id funding_amount; do
  [[ -z "$account_id" ]] && continue
  [[ -z "$funding_amount" ]] && funding_amount="2000.00"
  compose exec -T postgres psql -U postgres -d wallet_service -v ON_ERROR_STOP=1 -c \
    "INSERT INTO wallet (wallet_id, account_id, currency, balance)
     VALUES ('$account_id', '$account_id', 'HKD', $funding_amount)
     ON CONFLICT (wallet_id) DO NOTHING;" >/dev/null </dev/null
done </tmp/mvp-random-accounts.txt

echo "[MVP-RANDOM] Creating race..."
NOW_UTC="$(date -u +"%Y-%m-%dT%H:%M:%SZ")"
python3 - "$SCENARIO_JSON" <<'PY' >/tmp/mvp-random-race-create.json
import json
import sys
from pathlib import Path
scenario = json.loads(Path(sys.argv[1]).read_text(encoding="utf-8"))
race = scenario["race"]
payload = {
    "raceId": race["raceId"],
    "meetingId": race["meetingId"],
    "raceNumber": race["raceNumber"],
    "scheduledStartTime": "__NOW_UTC__",
    "meetingName": race["meetingName"],
    "venue": race["venue"],
    "pools": [{"poolId": p["poolId"], "poolCode": p["poolCode"]} for p in scenario["pools"]],
}
print(json.dumps(payload, separators=(",", ":")))
PY
sed -i "s/__NOW_UTC__/$NOW_UTC/" /tmp/mvp-random-race-create.json
curl_in_stack -fsS -X POST "http://event-service:8080/api/v1/races" \
  -H "Content-Type: application/json" \
  -d "$(cat /tmp/mvp-random-race-create.json)" >/tmp/mvp-random-race-create-response.json

RACE_ID="$(python3 - "$SCENARIO_JSON" <<'PY'
import json
import sys
from pathlib import Path
scenario = json.loads(Path(sys.argv[1]).read_text(encoding="utf-8"))
print(scenario["race"]["raceId"])
PY
)"
curl_in_stack -fsS -X POST "http://event-service:8080/api/v1/races/$RACE_ID/open" \
  -H "Content-Type: application/json" \
  -d "{\"occurredAt\":\"$NOW_UTC\"}" >/dev/null

echo "[MVP-RANDOM] Creating and activating pools..."
python3 - "$SCENARIO_JSON" <<'PY' >/tmp/mvp-random-pools.tsv
import json
import sys
from pathlib import Path
scenario = json.loads(Path(sys.argv[1]).read_text(encoding="utf-8"))
for pool in scenario["pools"]:
    print(f'{pool["poolId"]}\t{pool["poolType"]}')
PY
while IFS=$'\t' read -r pool_id pool_type; do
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
done </tmp/mvp-random-pools.tsv

echo "[MVP-RANDOM] Placing randomized bets..."
python3 - "$SCENARIO_JSON" <<'PY' >/tmp/mvp-random-bets.jsonl
import json
import sys
from pathlib import Path
scenario = json.loads(Path(sys.argv[1]).read_text(encoding="utf-8"))
for bet in scenario["bets"]:
    payload = {
        "ticketId": bet["ticketId"],
        "requestId": bet["requestId"],
        "correlationId": bet["requestId"],
        "accountId": bet["accountId"],
        "channel": "ONLINE",
        "currency": "HKD",
        "bets": [
            {
                "betId": bet["betId"],
                "poolId": bet["poolId"],
                "betUnit": 1.0,
                "baseStake": float(bet["stake"]),
                "combinationsCount": 1,
                "totalStake": float(bet["stake"]),
                "selection": bet["selection"],
            }
        ],
    }
    print(json.dumps(payload, separators=(",", ":")))
PY

line_no=0
while IFS= read -r request_body; do
  [[ -z "$request_body" ]] && continue
  line_no=$((line_no + 1))
  response_file="/tmp/mvp-random-place-${line_no}.json"
  if ! curl_in_stack -sS -o "$response_file" -w "%{http_code}" -X POST \
    "http://wagering-service:8080/api/v1/wagering/tickets" \
    -H "Content-Type: application/json" \
    -d "$request_body" >/tmp/mvp-random-status.txt; then
    echo "[MVP-RANDOM] Ticket placement transport failed at line ${line_no}" >&2
    cat "$response_file" >&2 || true
    exit 1
  fi
  http_status="$(cat /tmp/mvp-random-status.txt)"
  if [[ "$http_status" != "201" ]]; then
    echo "[MVP-RANDOM] Ticket placement failed at line ${line_no} with HTTP ${http_status}" >&2
    cat "$response_file" >&2 || true
    exit 1
  fi
done </tmp/mvp-random-bets.jsonl

echo "[MVP-RANDOM] Closing race and publishing randomized result..."
curl_in_stack -fsS -X POST "http://event-service:8080/api/v1/races/$RACE_ID/close" \
  -H "Content-Type: application/json" \
  -d "{\"occurredAt\":\"$NOW_UTC\"}" >/dev/null
OFFICIAL_OUTCOME="$(python3 - "$SCENARIO_JSON" <<'PY'
import json
import sys
from pathlib import Path
scenario = json.loads(Path(sys.argv[1]).read_text(encoding="utf-8"))
print(scenario["officialOutcome"])
PY
)"
curl_in_stack -fsS -X POST "http://event-service:8080/api/v1/races/$RACE_ID/result" \
  -H "Content-Type: application/json" \
  -d "{
    \"officialOutcome\":\"$OFFICIAL_OUTCOME\",
    \"publishedAt\":\"$NOW_UTC\",
    \"sourceSystem\":\"MVP-RANDOM\",
    \"remarks\":\"seeded random scenario\"
  }" >/dev/null

echo "[MVP-RANDOM] Waiting for settlement projections..."
python3 - "$SCENARIO_JSON" <<'PY' >/tmp/mvp-random-pool-ids.txt
import json
import sys
from pathlib import Path
scenario = json.loads(Path(sys.argv[1]).read_text(encoding="utf-8"))
for pool in scenario["pools"]:
    print(pool["poolId"])
PY
while IFS= read -r pool_id; do
  wait_settlement_projection "$pool_id" "/tmp/mvp-random-settlement-${pool_id}.json"
done </tmp/mvp-random-pool-ids.txt

echo "[MVP-RANDOM] Capturing wallet views..."
while IFS=$'\t' read -r account_id _funding_amount; do
  [[ -z "$account_id" ]] && continue
  curl_in_stack -fsS "http://wallet-service:8080/api/v1/wallets/$account_id" \
    -H "X-Account-Id: $account_id" >/tmp/mvp-random-wallet-${account_id}.json
done </tmp/mvp-random-accounts.txt

echo "[MVP-RANDOM] Validating evidence..."
python3 - "$SCENARIO_JSON" <<'PY' >/tmp/mvp-random-summary.json
import json
import math
import sys
from collections import Counter, defaultdict
from pathlib import Path

scenario = json.loads(Path(sys.argv[1]).read_text(encoding="utf-8"))
bets_by_pool = defaultdict(list)
bets_by_account = defaultdict(list)
for bet in scenario["bets"]:
    bets_by_pool[bet["poolId"]].append(bet)
    bets_by_account[bet["accountId"]].append(bet)

for pool_id, expected_bets in bets_by_pool.items():
    settlement_path = Path(f"/tmp/mvp-random-settlement-{pool_id}.json")
    settlement = json.loads(settlement_path.read_text(encoding="utf-8"))
    actual_total = int(settlement.get("totalBets") or 0)
    if actual_total != len(expected_bets):
        raise SystemExit(f"{pool_id}: expected totalBets={len(expected_bets)} got {actual_total}")

    payout_sum = 0.0
    for bet in settlement.get("bets") or []:
        payout_sum += float(bet.get("payout") or 0.0)
    declared_total = float(settlement.get("totalPayout") or 0.0)
    if not math.isclose(payout_sum, declared_total, rel_tol=1e-9, abs_tol=1e-9):
        raise SystemExit(f"{pool_id}: payout sum {payout_sum} != totalPayout {declared_total}")

for account_id, account_bets in bets_by_account.items():
    wallet = json.loads(Path(f"/tmp/mvp-random-wallet-{account_id}.json").read_text(encoding="utf-8"))
    transactions = wallet.get("transactions") or []
    debit_refs = {txn.get("referenceId") for txn in transactions if (txn.get("type") or "").upper() == "DEBIT"}
    expected_ticket_refs = {bet["ticketId"] for bet in account_bets}
    if not expected_ticket_refs.issubset(debit_refs):
        missing = sorted(expected_ticket_refs - debit_refs)
        raise SystemExit(f"{account_id}: missing debit refs for tickets {missing}")

summary = {
    "seed": scenario["seed"],
    "raceId": scenario["race"]["raceId"],
    "officialOutcome": scenario["officialOutcome"],
    "betsPerPool": scenario["betsPerPool"],
    "runnerCount": scenario["runnerCount"],
    "poolCount": len(scenario["pools"]),
    "totalBets": len(scenario["bets"]),
    "accounts": len(scenario["accounts"]),
}
print(json.dumps(summary, indent=2))
PY

cat /tmp/mvp-random-summary.json
echo "[MVP-RANDOM] Success. Evidence: /tmp/mvp-random-summary.json"
