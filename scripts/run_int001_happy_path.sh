#!/usr/bin/env bash

set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

ACCOUNT_ID="acct-int001-1"
WALLET_ID="$ACCOUNT_ID"
POOL_ID="pool-int001-1"
BET_ID="bet-int001-1"
TICKET_ID="ticket-int001-1"
REQUEST_ID="req-int001-1"
POOL_REF_ID="$(uuidgen | tr '[:upper:]' '[:lower:]')"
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

curl_in_stack() {
  docker run --rm --network zero-system_default curlimages/curl:8.8.0 "$@"
}

echo "[INT-001] Resetting local compose state..."
docker compose down -v --remove-orphans >/dev/null 2>&1 || true

echo "[INT-001] Starting minimum infra..."
docker compose up -d postgres kafka connect
rm -f /tmp/int001-wallet.json /tmp/int001-settlement.json /tmp/int001-race.json

wait_connect() {
  local retries=90
  for _ in $(seq 1 "$retries"); do
    if curl -fsS "http://localhost:18083/connectors" >/dev/null 2>&1; then
      echo "  - kafka connect reachable"
      return 0
    fi
    sleep 2
  done
  echo "Kafka Connect readiness timeout: http://localhost:18083/connectors" >&2
  exit 1
}

wait_connector() {
  local label="$1"
  local connector_file="$2"
  local retries=60
  local status_json=""

  for _ in $(seq 1 "$retries"); do
    if status_json="$(CONNECTOR_FILE="$connector_file" ./infra/debezium/scripts/status-wallet-connector.sh 2>/dev/null)"; then
      if CONNECTOR_STATUS_JSON="$status_json" python3 - <<'PY'
import json
import os
import sys

data = json.loads(os.environ["CONNECTOR_STATUS_JSON"])
connector_state = data.get("connector", {}).get("state")
task_states = [task.get("state") for task in data.get("tasks", [])]
if connector_state != "RUNNING":
    raise SystemExit(1)
if not task_states:
    raise SystemExit(1)
if any(state != "RUNNING" for state in task_states):
    raise SystemExit(1)
PY
      then
        printf '%s\n' "$status_json"
        return 0
      fi
    fi
    sleep 2
  done

  if [[ -n "$status_json" ]]; then
    printf '%s\n' "$status_json" >&2
  fi
  echo "${label} connector did not reach RUNNING with at least one RUNNING task." >&2
  exit 1
}

wait_pool_registration() {
  local retries=90
  for _ in $(seq 1 "$retries"); do
    if docker compose exec -T postgres psql -U postgres -d pool_service -tAc \
      "select 1 from pool_odds_projection where pool_id = '$POOL_ID' limit 1" | grep -q 1; then
      echo "  - pool registration observed"
      return 0
    fi
    sleep 2
  done
  echo "Pool registration not observed for pool $POOL_ID" >&2
  exit 1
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
  docker compose exec -T kafka /opt/kafka/bin/kafka-topics.sh \
    --bootstrap-server kafka:9092 \
    --create \
    --if-not-exists \
    --topic "$topic" \
    --partitions 3 \
    --replication-factor 1 >/dev/null
done

echo "[INT-001] Building minimum services..."
for service in event-service wallet-service wagering-service pool-service dividend-service settlement-service; do
  docker compose build "$service"
done

echo "[INT-001] Starting minimum services..."
docker compose up -d event-service wallet-service wagering-service pool-service dividend-service settlement-service

echo "[INT-001] Waiting for service health endpoints..."
wait_health() {
  local name="$1"
  local url="$2"
  local retries=90
  for _ in $(seq 1 "$retries"); do
    if curl_in_stack -fsS "$url" >/dev/null 2>&1; then
      echo "  - $name healthy"
      return 0
    fi
    sleep 2
  done
  echo "Service health timeout: $name ($url)" >&2
  exit 1
}

wait_health "event-service" "http://event-service:8080/actuator/health"
wait_health "wallet-service" "http://wallet-service:8080/actuator/health"
wait_health "wagering-service" "http://wagering-service:8080/actuator/health"
wait_health "pool-service" "http://pool-service:8080/actuator/health"
wait_health "dividend-service" "http://dividend-service:8080/actuator/health"
wait_health "settlement-service" "http://settlement-service:8080/actuator/health"

echo "[INT-001] Registering wallet outbox connector..."
./infra/debezium/scripts/register-wallet-connector.sh

echo "[INT-001] Registering settlement outbox connector..."
CONNECTOR_FILE="./infra/debezium/connectors/settlement-outbox.json" \
  ./infra/debezium/scripts/register-wallet-connector.sh

echo "[INT-001] Waiting for wallet outbox connector task..."
wait_connector "Wallet outbox" "./infra/debezium/connectors/wallet-outbox.json"

echo "[INT-001] Waiting for settlement outbox connector task..."
wait_connector "Settlement outbox" "./infra/debezium/connectors/settlement-outbox.json"

echo "[INT-001] Seeding wallet account..."
docker compose exec -T postgres psql -U postgres -d wallet_service -v ON_ERROR_STOP=1 -c \
  "INSERT INTO wallet (wallet_id, account_id, currency, balance)
   VALUES ('$WALLET_ID', '$ACCOUNT_ID', 'HKD', 100.00)
   ON CONFLICT (wallet_id) DO NOTHING;"

echo "[INT-001] Creating race..."
curl_in_stack -fsS -X POST "http://event-service:8080/api/v1/races" \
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
        \"poolId\":\"$POOL_REF_ID\",
        \"poolCode\":\"WIN\"
      }
    ]
  }" >/tmp/int001-race.json

RACE_ID="$RACE_ID" POOL_REF_ID="$POOL_REF_ID" python3 - <<'PY'
import json
import os
from pathlib import Path

race = json.loads(Path("/tmp/int001-race.json").read_text())
if race.get("raceId") != os.environ["RACE_ID"]:
    raise SystemExit("Created race response missing expected raceId")
pools = race.get("pools") or []
if not any(pool.get("poolId") == os.environ["POOL_REF_ID"] and pool.get("poolCode") == "WIN" for pool in pools):
    raise SystemExit("Created race response missing expected WIN pool reference")
PY

echo "[INT-001] Opening race..."
curl_in_stack -fsS -X POST "http://event-service:8080/api/v1/races/$RACE_ID/open" \
  -H "Content-Type: application/json" \
  -d "{\"occurredAt\":\"$NOW_UTC\"}" >/dev/null

echo "[INT-001] Creating and activating pool..."
curl_in_stack -fsS -X POST "http://pool-service:8080/api/v1/pools" \
  -H "Content-Type: application/json" \
  -d "{
    \"poolId\":\"$POOL_ID\",
    \"raceId\":\"$RACE_ID\",
    \"poolType\":\"WIN\",
    \"commissionRate\":0.0,
    \"minimumStake\":1.0,
    \"currency\":\"HKD\"
  }" >/dev/null

curl_in_stack -fsS -X PATCH "http://pool-service:8080/api/v1/pools/$POOL_ID/status" \
  -H "Content-Type: application/json" \
  -d "{\"status\":\"ACTIVE\"}" >/dev/null

echo "[INT-001] Placing one remote/account-wallet bet..."
curl_in_stack -fsS -X POST "http://wagering-service:8080/api/v1/wagering/tickets" \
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

echo "[INT-001] Waiting for pool registration..."
wait_pool_registration

echo "[INT-001] Closing race and publishing result..."
curl_in_stack -fsS -X POST "http://event-service:8080/api/v1/races/$RACE_ID/close" \
  -H "Content-Type: application/json" \
  -d "{\"occurredAt\":\"$NOW_UTC\"}" >/dev/null

curl_in_stack -fsS -X POST "http://event-service:8080/api/v1/races/$RACE_ID/result" \
  -H "Content-Type: application/json" \
  -d "{
    \"officialOutcome\":\"1-2-3\",
    \"publishedAt\":\"$NOW_UTC\",
    \"sourceSystem\":\"INT-001\",
    \"remarks\":\"happy path\"
  }" >/dev/null

echo "[INT-001] Verifying race result view..."
curl_in_stack -fsS "http://event-service:8080/api/v1/races/$RACE_ID" >/tmp/int001-race.json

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
for _ in $(seq 1 90); do
  if curl_in_stack -fsS "http://settlement-service:8080/api/v1/settlements/pools/$POOL_ID" >/tmp/int001-settlement.json 2>/dev/null; then
    break
  fi
  sleep 2
done

if [[ ! -s /tmp/int001-settlement.json ]]; then
  echo "Settlement not observed for pool $POOL_ID" >&2
  exit 1
fi

POOL_ID="$POOL_ID" BET_ID="$BET_ID" python3 - <<'PY'
import json
import os
from pathlib import Path

settlement = json.loads(Path("/tmp/int001-settlement.json").read_text())
if settlement.get("poolId") != os.environ["POOL_ID"]:
    raise SystemExit("Settlement view missing expected poolId")
if settlement.get("currency") != "HKD":
    raise SystemExit("Settlement view missing expected currency")
if settlement.get("totalBets") != 1:
    raise SystemExit("Settlement view missing expected totalBets=1")
if float(settlement.get("totalPayout") or 0) <= 0:
    raise SystemExit("Settlement totalPayout must be positive")
bets = settlement.get("bets") or []
if not any(bet.get("betId") == os.environ["BET_ID"] and float(bet.get("payout") or 0) > 0 for bet in bets):
    raise SystemExit("Settlement bet view missing expected winning bet payout")
PY

echo "[INT-001] Fetching wallet transactions..."
curl_in_stack -fsS "http://wallet-service:8080/api/v1/wallets/$WALLET_ID" \
  -H "X-Account-Id: $ACCOUNT_ID" >/tmp/int001-wallet.json

WALLET_ID="$WALLET_ID" TICKET_ID="$TICKET_ID" python3 - <<'PY'
import json
import os
from pathlib import Path

wallet = json.loads(Path("/tmp/int001-wallet.json").read_text())
if wallet.get("walletId") != os.environ["WALLET_ID"]:
    raise SystemExit("Wallet lookup returned unexpected walletId")
if float(wallet.get("balance") or 0) <= 100.0:
    raise SystemExit("Wallet balance did not increase after winning payout")
transactions = wallet.get("transactions") or []
if not any(txn.get("type") == "DEBIT" and txn.get("referenceId") == os.environ["TICKET_ID"] for txn in transactions):
    raise SystemExit("Wallet debit transaction not observed for ticket")
if not any(txn.get("type") in {"CREDIT", "PAYOUT"} and txn.get("referenceId") == os.environ["TICKET_ID"] for txn in transactions):
    raise SystemExit("Wallet payout transaction not observed for ticket")
PY

echo
echo "[INT-001] SUCCESS"
echo "raceId=$RACE_ID"
echo "poolId=$POOL_ID"
echo "accountId=$ACCOUNT_ID"
echo "connect url: http://localhost:18083"
echo "wallet response: /tmp/int001-wallet.json"
echo "settlement response: /tmp/int001-settlement.json"
