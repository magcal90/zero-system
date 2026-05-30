#!/usr/bin/env bash

set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"
source "${ROOT_DIR}/scripts/lib/runtime_connector_guardrails.sh"

ACCOUNT_ID="acct-int001-1"
WALLET_ID="$ACCOUNT_ID"
LOSING_ACCOUNT_ID="acct-int001-2"
LOSING_WALLET_ID="$LOSING_ACCOUNT_ID"
POOL_ID="$(uuidgen | tr '[:upper:]' '[:lower:]')"
BET_ID="bet-int001-1"
TICKET_ID="ticket-int001-1"
REQUEST_ID="req-int001-1"
LOSING_BET_ID="bet-int001-2"
LOSING_TICKET_ID="ticket-int001-2"
LOSING_REQUEST_ID="req-int001-2"
RACE_ID="$(uuidgen | tr '[:upper:]' '[:lower:]')"
MEETING_ID="$(uuidgen | tr '[:upper:]' '[:lower:]')"
NOW_UTC="$(date -u +"%Y-%m-%dT%H:%M:%SZ")"
RUN_STARTED_EPOCH="$(date +%s)"

CONNECT_TIMEOUT_SEC="${INT001_CONNECT_TIMEOUT_SEC:-120}"
CONNECTOR_TIMEOUT_SEC="${INT001_CONNECTOR_TIMEOUT_SEC:-120}"
SERVICE_HEALTH_TIMEOUT_SEC="${INT001_SERVICE_HEALTH_TIMEOUT_SEC:-300}"
POOL_REG_TIMEOUT_SEC="${INT001_POOL_REG_TIMEOUT_SEC:-90}"
SETTLEMENT_TIMEOUT_SEC="${INT001_SETTLEMENT_TIMEOUT_SEC:-120}"
WALLET_TX_TIMEOUT_SEC="${INT001_WALLET_TX_TIMEOUT_SEC:-120}"
PRE_CONNECTOR_PREFLIGHT_TIMEOUT_SEC="${INT001_PRE_CONNECTOR_PREFLIGHT_TIMEOUT_SEC:-90}"
POSTGRES_CONN_USAGE_MAX_PCT="${INT001_POSTGRES_CONN_USAGE_MAX_PCT:-85}"
CONNECT_RUNNING_TASKS_MAX="${INT001_CONNECT_RUNNING_TASKS_MAX:-32}"
SKIP_COMPOSE_BUILD="${SKIP_COMPOSE_BUILD:-false}"
DIVIDEND_SERVICE_ENABLED="${INT001_DIVIDEND_SERVICE_ENABLED:-false}"
SETTLEMENT_RESULTING_PUBLISHER_ENABLED="${ZERO_SETTLEMENT_RESULTING_PUBLISHER_ENABLED:-true}"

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

if [[ "${DIVIDEND_SERVICE_ENABLED,,}" == "true" && "${SETTLEMENT_RESULTING_PUBLISHER_ENABLED,,}" == "true" ]]; then
  echo "[INT-001] Refusing to run with both dividend-service and Settlement resulting publisher enabled." >&2
  echo "[INT-001] Use ZERO_SETTLEMENT_RESULTING_PUBLISHER_ENABLED=false for passive mode, or INT001_DIVIDEND_SERVICE_ENABLED=false for cutover proof." >&2
  exit 1
fi

if [[ "${DIVIDEND_SERVICE_ENABLED,,}" != "true" && "${SETTLEMENT_RESULTING_PUBLISHER_ENABLED,,}" != "true" ]]; then
  echo "[INT-001] Refusing to run without an active dividend publisher." >&2
  echo "[INT-001] Set ZERO_SETTLEMENT_RESULTING_PUBLISHER_ENABLED=true when INT001_DIVIDEND_SERVICE_ENABLED=false." >&2
  exit 1
fi

curl_in_stack() {
  docker run --rm --network zero-system_default curlimages/curl:8.8.0 "$@"
}

curl_in_stack_dns_retry() {
  local max_attempts="${INT001_DNS_RETRY_ATTEMPTS:-5}"
  local delay_seconds="${INT001_DNS_RETRY_DELAY_SEC:-2}"
  local attempt=1
  local exit_code=0

  while (( attempt <= max_attempts )); do
    if curl_in_stack "$@"; then
      return 0
    fi
    exit_code=$?
    # Retry only transient Docker DNS resolution failures.
    if (( exit_code != 6 || attempt == max_attempts )); then
      return "$exit_code"
    fi
    sleep "$delay_seconds"
    ((attempt++))
  done

  return "$exit_code"
}

compose() {
  if [[ "${DIVIDEND_SERVICE_ENABLED,,}" == "true" ]]; then
    "${DOCKER_COMPOSE[@]}" --profile legacy-dividend "$@"
  else
    "${DOCKER_COMPOSE[@]}" "$@"
  fi
}

start_minimum_infra() {
  local attempts="${INT001_INFRA_START_ATTEMPTS:-3}"
  local retry_delay_sec="${INT001_INFRA_RETRY_DELAY_SEC:-5}"
  local attempt=1
  local rc=0

  while (( attempt <= attempts )); do
    if compose up -d postgres kafka connect; then
      return 0
    fi
    rc=$?
    echo "[INT-001] Infra startup attempt ${attempt}/${attempts} failed (exit=${rc})." >&2
    docker inspect -f 'name={{.Name}} state={{.State.Status}} exit={{.State.ExitCode}} oom={{.State.OOMKilled}}' zero-system-kafka-1 2>/dev/null >&2 || true
    compose logs --no-color --tail=80 kafka >&2 || true

    if (( attempt == attempts )); then
      return "$rc"
    fi

    echo "[INT-001] Retrying infra startup after reset..." >&2
    compose down -v --remove-orphans >/dev/null 2>&1 || true
    sleep "$retry_delay_sec"
    ((attempt++))
  done

  return "$rc"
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
      WAIT_UNTIL_LAST_ELAPSED="$elapsed"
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

POOL_REG_ELAPSED_SEC="-1"
SETTLEMENT_PROJECTION_ELAPSED_SEC="-1"
CRITICAL_FLOW_ELAPSED_SEC="-1"

echo "[INT-001] Resetting local compose state..."
compose down -v --remove-orphans >/dev/null 2>&1 || true

echo "[INT-001] Starting minimum infra..."
start_minimum_infra
rm -f /tmp/int001-wallet.json /tmp/int001-settlement.json /tmp/int001-race.json

wait_connect() {
  wait_until \
    "$CONNECT_TIMEOUT_SEC" \
    2 \
    "kafka connect reachable" \
    "Kafka Connect readiness timeout: http://localhost:18083/connectors" \
    curl -fsS "http://localhost:18083/connectors" >/dev/null 2>&1
}

wait_connector() {
  local label="$1"
  local connector_file="$2"
  if ! rg_wait_for_connector_running "[INT-001]" "http://localhost:18083" "$connector_file" "$CONNECTOR_TIMEOUT_SEC" >/dev/null; then
    echo "[INT-001] ${label} connector did not reach RUNNING with at least one RUNNING task" >&2
    exit 1
  fi
}

wait_pre_connector_capacity() {
  if ! rg_wait_pre_connector_capacity \
    "[INT-001]" \
    "http://localhost:18083" \
    "$PRE_CONNECTOR_PREFLIGHT_TIMEOUT_SEC" \
    "$POSTGRES_CONN_USAGE_MAX_PCT" \
    "$CONNECT_RUNNING_TASKS_MAX"; then
    exit 1
  fi
}

wait_pool_registration() {
  check_pool_registration() {
    compose exec -T postgres psql -U postgres -d pool_service -tAc \
      "select 1 from pool_odds_projection where pool_id = '$POOL_ID' limit 1" | grep -q 1
  }

  if ! wait_until \
    "$POOL_REG_TIMEOUT_SEC" \
    2 \
    "pool registration observed" \
    "Pool registration not observed for pool $POOL_ID" \
    check_pool_registration; then
    exit 1
  fi
  POOL_REG_ELAPSED_SEC="$WAIT_UNTIL_LAST_ELAPSED"
}

list_active_connector_files() {
  local mode="$1"
  local active_services="event-service,wallet-service,wagering-service,pool-service,settlement-service,notification-service,event-info-service,online-sale-service"
  if [[ "${DIVIDEND_SERVICE_ENABLED,,}" == "true" ]]; then
    active_services="${active_services},dividend-service"
  fi
  MANIFEST_PATH="./ops/debezium/connectors/manifest.yaml" MANIFEST_MODE="$mode" ACTIVE_SERVICES="$active_services" python3 - <<'PY'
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

echo "[INT-001] Waiting for Kafka Connect..."
wait_connect

echo "[INT-001] Ensuring canonical topics exist..."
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

echo "[INT-001] Building minimum services..."
runtime_services=(event-service wallet-service wagering-service pool-service settlement-service notification-service event-info-service online-sale-service)
if [[ "${DIVIDEND_SERVICE_ENABLED,,}" == "true" ]]; then
  runtime_services=(event-service wallet-service wagering-service pool-service dividend-service settlement-service notification-service event-info-service online-sale-service)
fi

if [[ "${SKIP_COMPOSE_BUILD,,}" != "true" ]]; then
  for service in "${runtime_services[@]}"; do
    compose build "$service"
  done
else
  echo "[INT-001] SKIP_COMPOSE_BUILD=true, skipping compose build and using existing local images"
fi

echo "[INT-001] Starting minimum services..."
compose up -d "${runtime_services[@]}"

echo "[INT-001] Waiting for service health endpoints..."
wait_health() {
  local name="$1"
  local url="$2"
  dump_service_health_diagnostics() {
    local service="$1"
    local health_url="$2"
    echo "[INT-001] Health diagnostics for ${service}" >&2
    compose ps "$service" >&2 || true
    compose logs --tail=160 "$service" >&2 || true
    echo "[INT-001] Direct health probe (in compose network): ${health_url}" >&2
    curl_in_stack "$health_url" >&2 || true
  }

  check_service_health() {
    curl_in_stack -fsS "$url" >/dev/null 2>&1
  }

  if ! wait_until \
    "$SERVICE_HEALTH_TIMEOUT_SEC" \
    2 \
    "$name healthy" \
    "Service health timeout: $name ($url)" \
    check_service_health; then
    dump_service_health_diagnostics "$name" "$url"
    exit 1
  fi
}

wait_health "event-service" "http://event-service:8080/actuator/health"
wait_health "wallet-service" "http://wallet-service:8080/actuator/health"
wait_health "wagering-service" "http://wagering-service:8080/actuator/health"
wait_health "pool-service" "http://pool-service:8080/actuator/health"
if [[ "${DIVIDEND_SERVICE_ENABLED,,}" == "true" ]]; then
  wait_health "dividend-service" "http://dividend-service:8080/actuator/health"
else
  echo "[INT-001] INT001_DIVIDEND_SERVICE_ENABLED=false, skipping dividend-service startup"
fi
wait_health "settlement-service" "http://settlement-service:8080/actuator/health"
wait_health "notification-service" "http://notification-service:8080/actuator/health"
wait_health "event-info-service" "http://event-info-service:8080/actuator/health"
wait_health "online-sale-service" "http://online-sale-service:8080/actuator/health"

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
  echo "[INT-001] Registering ${connector_name}..."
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
  echo "[INT-001] Waiting for ${connector_name} task..."
  wait_connector "$connector_name" "$connector_file"
done

echo "[INT-001] Seeding wallet account..."
compose exec -T postgres psql -U postgres -d wallet_service -v ON_ERROR_STOP=1 -c \
  "INSERT INTO wallet (wallet_id, account_id, currency, balance)
   VALUES ('$WALLET_ID', '$ACCOUNT_ID', 'HKD', 100.00)
   ON CONFLICT (wallet_id) DO NOTHING;"

compose exec -T postgres psql -U postgres -d wallet_service -v ON_ERROR_STOP=1 -c \
  "INSERT INTO wallet (wallet_id, account_id, currency, balance)
   VALUES ('$LOSING_WALLET_ID', '$LOSING_ACCOUNT_ID', 'HKD', 100.00)
   ON CONFLICT (wallet_id) DO NOTHING;"

echo "[INT-001] Creating race..."
curl_in_stack_dns_retry -fsS -X POST "http://event-service:8080/api/v1/races" \
  -H "Content-Type: application/json" \
  -d "{
    \"raceId\":\"$RACE_ID\",
    \"meetingId\":\"$MEETING_ID\",
    \"raceNumber\":1,
    \"scheduledStartTime\":\"$NOW_UTC\",
    \"meetingName\":\"INT-001 Meeting\",
    \"venue\":\"INT-001 Venue\",
    \"pools\":[
      {
        \"poolId\":\"$POOL_ID\",
        \"poolCode\":\"WIN\"
      }
    ]
  }" >/tmp/int001-race.json

RACE_ID="$RACE_ID" POOL_ID="$POOL_ID" python3 - <<'PY'
import json
import os
from pathlib import Path

race = json.loads(Path("/tmp/int001-race.json").read_text())
if race.get("raceId") != os.environ["RACE_ID"]:
    raise SystemExit("Created race response missing expected raceId")
pools = race.get("pools") or []
if not any(pool.get("poolId") == os.environ["POOL_ID"] and pool.get("poolCode") == "WIN" for pool in pools):
    raise SystemExit("Created race response missing expected WIN pool reference")
PY

echo "[INT-001] Opening race..."
curl_in_stack_dns_retry -fsS -X POST "http://event-service:8080/api/v1/races/$RACE_ID/open" \
  -H "Content-Type: application/json" \
  -d "{\"occurredAt\":\"$NOW_UTC\"}" >/dev/null

echo "[INT-001] Creating and activating pool..."
curl_in_stack_dns_retry -fsS -X POST "http://pool-service:8080/api/v1/pools" \
  -H "Content-Type: application/json" \
  -d "{
    \"poolId\":\"$POOL_ID\",
    \"raceId\":\"$RACE_ID\",
    \"poolType\":\"WIN\",
    \"commissionRate\":0.0,
    \"minimumStake\":1.0,
    \"currency\":\"HKD\"
  }" >/dev/null

curl_in_stack_dns_retry -fsS -X PATCH "http://pool-service:8080/api/v1/pools/$POOL_ID/status" \
  -H "Content-Type: application/json" \
  -d "{\"status\":\"ACTIVE\"}" >/dev/null

echo "[INT-001] Placing one winning and one losing remote/account-wallet bet..."
CRITICAL_FLOW_STARTED_EPOCH="$(date +%s)"
curl_in_stack_dns_retry -fsS -X POST "http://wagering-service:8080/api/v1/wagering/tickets" \
  -H "Content-Type: application/json" \
  -d "{
    \"ticketId\":\"$TICKET_ID\",
    \"requestId\":\"$REQUEST_ID\",
    \"correlationId\":\"$REQUEST_ID\",
    \"accountId\":\"$ACCOUNT_ID\",
    \"channel\":\"ONLINE\",
    \"currency\":\"HKD\",
    \"bets\":[
      {
        \"betId\":\"$BET_ID\",
        \"poolId\":\"$POOL_ID\",
        \"betUnit\":1.0,
        \"baseStake\":10.0,
        \"combinationsCount\":1,
        \"totalStake\":10.0,
        \"selection\":{
          \"poolType\":\"WIN\",
          \"selectionFormat\":\"SIMPLE\",
          \"placeMasks\":[1],
          \"lineCount\":1,
          \"metadata\":{\"runner\":\"1\"}
        }
      }
    ]
  }" >/dev/null

curl_in_stack_dns_retry -fsS -X POST "http://wagering-service:8080/api/v1/wagering/tickets" \
  -H "Content-Type: application/json" \
  -d "{
    \"ticketId\":\"$LOSING_TICKET_ID\",
    \"requestId\":\"$LOSING_REQUEST_ID\",
    \"correlationId\":\"$LOSING_REQUEST_ID\",
    \"accountId\":\"$LOSING_ACCOUNT_ID\",
    \"channel\":\"ONLINE\",
    \"currency\":\"HKD\",
    \"bets\":[
      {
        \"betId\":\"$LOSING_BET_ID\",
        \"poolId\":\"$POOL_ID\",
        \"betUnit\":1.0,
        \"baseStake\":10.0,
        \"combinationsCount\":1,
        \"totalStake\":10.0,
        \"selection\":{
          \"poolType\":\"WIN\",
          \"selectionFormat\":\"SIMPLE\",
          \"placeMasks\":[2],
          \"lineCount\":1,
          \"metadata\":{\"runner\":\"2\"}
        }
      }
    ]
  }" >/dev/null

echo "[INT-001] Waiting for pool registration..."
wait_pool_registration

echo "[INT-001] Closing race and publishing result..."
curl_in_stack_dns_retry -fsS -X POST "http://event-service:8080/api/v1/races/$RACE_ID/close" \
  -H "Content-Type: application/json" \
  -d "{\"occurredAt\":\"$NOW_UTC\"}" >/dev/null

curl_in_stack_dns_retry -fsS -X POST "http://event-service:8080/api/v1/races/$RACE_ID/result" \
  -H "Content-Type: application/json" \
  -d "{
    \"officialOutcome\":\"1-2-3\",
    \"publishedAt\":\"$NOW_UTC\",
    \"sourceSystem\":\"INT-001\",
    \"remarks\":\"happy path\"
  }" >/dev/null

echo "[INT-001] Verifying race result view..."
curl_in_stack_dns_retry -fsS "http://event-service:8080/api/v1/races/$RACE_ID" >/tmp/int001-race.json

RACE_ID="$RACE_ID" python3 - <<'PY'
import json
import os
from pathlib import Path

race = json.loads(Path("/tmp/int001-race.json").read_text())
if race.get("raceId") != os.environ["RACE_ID"]:
    raise SystemExit("Race lookup returned unexpected raceId")
result = race.get("result") or {}
if result.get("officialOutcome") != "1-2-3":
    raise SystemExit("Race result view missing expected official outcome")
PY

echo "[INT-001] Waiting for settlement projection..."
check_settlement_projection() {
  if ! curl_in_stack_dns_retry -fsS "http://settlement-service:8080/api/v1/settlements/pools/$POOL_ID" >/tmp/int001-settlement.json 2>/dev/null; then
    return 1
  fi

  POOL_ID="$POOL_ID" python3 - <<'PY' >/dev/null 2>&1
import json
import os
from pathlib import Path

raw = Path("/tmp/int001-settlement.json").read_text()
if not raw.strip():
    raise SystemExit(1)
data = json.loads(raw)
if data.get("poolId") != os.environ["POOL_ID"]:
    raise SystemExit(1)
PY
}

if ! wait_until \
  "$SETTLEMENT_TIMEOUT_SEC" \
  2 \
  "settlement projection observed" \
  "Settlement not observed for pool $POOL_ID" \
  check_settlement_projection; then
  exit 1
fi
SETTLEMENT_PROJECTION_ELAPSED_SEC="$WAIT_UNTIL_LAST_ELAPSED"
CRITICAL_FLOW_ENDED_EPOCH="$(date +%s)"
CRITICAL_FLOW_ELAPSED_SEC="$((CRITICAL_FLOW_ENDED_EPOCH - CRITICAL_FLOW_STARTED_EPOCH))"

POOL_ID="$POOL_ID" BET_ID="$BET_ID" python3 - <<'PY'
import json
import os
from pathlib import Path

settlement = json.loads(Path("/tmp/int001-settlement.json").read_text())
if settlement.get("poolId") != os.environ["POOL_ID"]:
    raise SystemExit("Settlement view missing expected poolId")
if settlement.get("currency") != "HKD":
    raise SystemExit("Settlement view missing expected currency")
if settlement.get("totalBets") != 2:
    raise SystemExit("Settlement view missing expected totalBets=2")
if float(settlement.get("totalPayout") or 0) <= 0:
    raise SystemExit("Settlement totalPayout must be positive")
bets = settlement.get("bets") or []
if not any(bet.get("betId") == os.environ["BET_ID"] and float(bet.get("payout") or 0) > 0 for bet in bets):
    raise SystemExit("Settlement bet view missing expected winning bet payout")
PY

echo "[INT-001] Fetching wallet transactions..."
check_wallet_transactions() {
  if ! curl_in_stack_dns_retry -fsS "http://wallet-service:8080/api/v1/wallets/$WALLET_ID" \
    -H "X-Account-Id: $ACCOUNT_ID" >/tmp/int001-wallet.json 2>/dev/null; then
    return 1
  fi

  WALLET_ID="$WALLET_ID" TICKET_ID="$TICKET_ID" BET_ID="$BET_ID" python3 - <<'PY' >/dev/null 2>&1
import json
import os
from pathlib import Path

wallet = json.loads(Path("/tmp/int001-wallet.json").read_text())
if wallet.get("walletId") != os.environ["WALLET_ID"]:
    raise SystemExit(1)
transactions = wallet.get("transactions") or []
debit = next((txn for txn in transactions if txn.get("type") == "DEBIT" and txn.get("referenceId") == os.environ["TICKET_ID"]), None)
if debit is None:
    raise SystemExit(1)
payout = next((txn for txn in transactions if txn.get("type") in {"CREDIT", "PAYOUT"} and txn.get("referenceId") == os.environ["BET_ID"]), None)
if payout is None:
    raise SystemExit(1)
if float(payout.get("amount") or 0) <= 0:
    raise SystemExit(1)
if float(wallet.get("balance") or 0) <= float(debit.get("balanceAfter") or 0):
    raise SystemExit(1)
PY
}

if ! wait_until \
  "$WALLET_TX_TIMEOUT_SEC" \
  2 \
  "wallet transactions observed" \
  "Wallet payout transaction not observed for bet" \
  check_wallet_transactions; then
  exit 1
fi

WALLET_ID="$WALLET_ID" TICKET_ID="$TICKET_ID" BET_ID="$BET_ID" python3 - <<'PY'
import json
import os
from pathlib import Path

wallet = json.loads(Path("/tmp/int001-wallet.json").read_text())
if wallet.get("walletId") != os.environ["WALLET_ID"]:
    raise SystemExit("Wallet lookup returned unexpected walletId")
transactions = wallet.get("transactions") or []
debit = next((txn for txn in transactions if txn.get("type") == "DEBIT" and txn.get("referenceId") == os.environ["TICKET_ID"]), None)
if debit is None:
    raise SystemExit("Wallet debit transaction not observed for ticket")
payout = next((txn for txn in transactions if txn.get("type") in {"CREDIT", "PAYOUT"} and txn.get("referenceId") == os.environ["BET_ID"]), None)
if payout is None:
    raise SystemExit("Wallet payout transaction not observed for bet")
if float(payout.get("amount") or 0) <= 0:
    raise SystemExit("Wallet payout amount must be positive")
if float(wallet.get("balance") or 0) <= float(debit.get("balanceAfter") or 0):
    raise SystemExit("Wallet balance did not improve after payout was applied")
PY

RUN_ENDED_EPOCH="$(date +%s)"
TOTAL_ELAPSED_SEC="$((RUN_ENDED_EPOCH - RUN_STARTED_EPOCH))"

python3 - <<'PY' \
  "$TOTAL_ELAPSED_SEC" \
  "$POOL_REG_ELAPSED_SEC" \
  "$SETTLEMENT_PROJECTION_ELAPSED_SEC" \
  "$CRITICAL_FLOW_ELAPSED_SEC" \
  "$RACE_ID" \
  "$POOL_ID" \
  "$REQUEST_ID"
import json
import sys
from pathlib import Path

payload = {
    "totalRuntimeSeconds": int(sys.argv[1]),
    "poolRegistrationSeconds": int(sys.argv[2]),
    "settlementProjectionSeconds": int(sys.argv[3]),
    "criticalFlowSeconds": int(sys.argv[4]),
    "raceId": sys.argv[5],
    "poolId": sys.argv[6],
    "requestId": sys.argv[7],
}
Path("/tmp/int001-latency.json").write_text(json.dumps(payload, indent=2), encoding="utf-8")
PY

echo
echo "[INT-001] SUCCESS"
echo "raceId=$RACE_ID"
echo "poolId=$POOL_ID"
echo "accountId=$ACCOUNT_ID"
echo "connect url: http://localhost:18083"
echo "wallet response: /tmp/int001-wallet.json"
echo "settlement response: /tmp/int001-settlement.json"
echo "latency evidence: /tmp/int001-latency.json"
