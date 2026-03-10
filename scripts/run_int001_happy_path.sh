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
RACE_ID="$(uuidgen | tr '[:upper:]' '[:lower:]')"
MEETING_ID="$(uuidgen | tr '[:upper:]' '[:lower:]')"
NOW_UTC="$(date -u +"%Y-%m-%dT%H:%M:%SZ")"

required_cmds=(docker uuidgen grep)
for cmd in "${required_cmds[@]}"; do
  if ! command -v "$cmd" >/dev/null 2>&1; then
    echo "Missing required command: $cmd" >&2
    exit 1
  fi
done

curl_in_stack() {
  docker run --rm --network zero-system_default curlimages/curl:8.8.0 "$@"
}

echo "[INT-001] Starting minimum infra..."
docker compose up -d postgres kafka

echo "[INT-001] Ensuring canonical topics exist..."
for topic in \
  zero.event.evt.v1 \
  zero.wagering.cmd.v1 \
  zero.wagering.evt.v1 \
  zero.pool.cmd.v1 \
  zero.pool.evt.v1 \
  zero.wallet.cmd.v1 \
  zero.wallet.evt.v1 \
  zero.dividend.evt.v1 \
  zero.settlement.evt.v1 \
  zero.ticket.evt.v1; do
  docker compose exec -T kafka /opt/kafka/bin/kafka-topics.sh \
    --bootstrap-server kafka:9092 \
    --create \
    --if-not-exists \
    --topic "$topic" \
    --partitions 3 \
    --replication-factor 1 >/dev/null
done

echo "[INT-001] Starting minimum services..."
COMPOSE_PARALLEL_LIMIT=1 docker compose up -d --build event-service wallet-service wagering-service pool-service dividend-service settlement-service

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
    \"venue\":\"INT-001 Venue\"
  }" >/dev/null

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

echo "[INT-001] Fetching wallet transactions..."
curl_in_stack -fsS "http://wallet-service:8080/api/v1/wallets/$WALLET_ID" \
  -H "X-Account-Id: $ACCOUNT_ID" >/tmp/int001-wallet.json

if ! grep -q '"DEBIT"' /tmp/int001-wallet.json; then
  echo "Wallet debit transaction not observed" >&2
  exit 1
fi

if ! grep -q '"CREDIT"' /tmp/int001-wallet.json; then
  echo "Wallet credit transaction not observed" >&2
  exit 1
fi

echo
echo "[INT-001] SUCCESS"
echo "raceId=$RACE_ID"
echo "poolId=$POOL_ID"
echo "accountId=$ACCOUNT_ID"
echo "wallet response: /tmp/int001-wallet.json"
echo "settlement response: /tmp/int001-settlement.json"
