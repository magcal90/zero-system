#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

OLDER_THAN_MINUTES=240
LIMIT=200
STRICT=0
WATCH_INTERVAL_SEC=0
ITERATIONS=1
OUTPUT_PATH="/tmp/settlement-wallet-reconciliation.json"
INT001_MODE=0

INT001_BET_ID="bet-int001-1"

usage() {
  cat <<'EOF'
Usage: ./scripts/reconcile_settlement_wallet.sh [options]

Reconcile settlement outcomes against wallet side effects (payout/refund) and emit an inspectable report.

Options:
  --older-than-minutes N   Look back window for settled bets (default: 240)
  --limit N                Max settled bets inspected per iteration (default: 200)
  --output PATH            JSON report path (default: /tmp/settlement-wallet-reconciliation.json)
  --strict                 Exit non-zero when any mismatch is found
  --watch-interval-sec N   Run periodically every N seconds (0 = single run)
  --iterations N           Number of iterations in watch mode (default: 1)
  --int001                 Restrict report to INT-001 betId
  --help                   Show this help
EOF
}

require_cmd() {
  if ! command -v "$1" >/dev/null 2>&1; then
    printf 'Missing required command: %s\n' "$1" >&2
    exit 1
  fi
}

if docker compose version >/dev/null 2>&1; then
  DOCKER_COMPOSE=(docker compose)
elif command -v docker-compose >/dev/null 2>&1; then
  DOCKER_COMPOSE=(docker-compose)
else
  printf 'Missing required command: docker compose or docker-compose\n' >&2
  exit 1
fi

compose() {
  "${DOCKER_COMPOSE[@]}" "$@"
}

compose_running() {
  compose ps --services --filter status=running | grep -Fxq "$1"
}

sql_escape() {
  printf "%s" "$1" | sed "s/'/''/g"
}

run_scalar() {
  local db="$1"
  local sql="$2"
  compose exec -T postgres psql -U postgres -v ON_ERROR_STOP=1 -P pager=off -d "$db" -A -t -F $'\t' -c "$sql"
}

while [[ $# -gt 0 ]]; do
  case "$1" in
    --older-than-minutes)
      [[ $# -ge 2 ]] || { printf 'Missing value for %s\n' "$1" >&2; exit 1; }
      OLDER_THAN_MINUTES="$2"
      shift 2
      ;;
    --limit)
      [[ $# -ge 2 ]] || { printf 'Missing value for %s\n' "$1" >&2; exit 1; }
      LIMIT="$2"
      shift 2
      ;;
    --output)
      [[ $# -ge 2 ]] || { printf 'Missing value for %s\n' "$1" >&2; exit 1; }
      OUTPUT_PATH="$2"
      shift 2
      ;;
    --strict)
      STRICT=1
      shift
      ;;
    --watch-interval-sec)
      [[ $# -ge 2 ]] || { printf 'Missing value for %s\n' "$1" >&2; exit 1; }
      WATCH_INTERVAL_SEC="$2"
      shift 2
      ;;
    --iterations)
      [[ $# -ge 2 ]] || { printf 'Missing value for %s\n' "$1" >&2; exit 1; }
      ITERATIONS="$2"
      shift 2
      ;;
    --int001)
      INT001_MODE=1
      shift
      ;;
    --help|-h)
      usage
      exit 0
      ;;
    *)
      printf 'Unknown argument: %s\n' "$1" >&2
      usage >&2
      exit 1
      ;;
  esac
done

[[ "$OLDER_THAN_MINUTES" =~ ^[0-9]+$ ]] || { printf '--older-than-minutes must be a non-negative integer\n' >&2; exit 1; }
[[ "$LIMIT" =~ ^[1-9][0-9]*$ ]] || { printf '--limit must be a positive integer\n' >&2; exit 1; }
[[ "$WATCH_INTERVAL_SEC" =~ ^[0-9]+$ ]] || { printf '--watch-interval-sec must be a non-negative integer\n' >&2; exit 1; }
[[ "$ITERATIONS" =~ ^[1-9][0-9]*$ ]] || { printf '--iterations must be a positive integer\n' >&2; exit 1; }

require_cmd docker
require_cmd sed
require_cmd awk
require_cmd python3

compose_running postgres || { printf 'postgres container is not running\n' >&2; exit 1; }

run_once() {
  local settlement_filter=""
  if [[ "$INT001_MODE" == "1" ]]; then
    settlement_filter="AND bs.bet_id = '$(sql_escape "$INT001_BET_ID")'"
  fi

  local settlement_sql="
SELECT bs.bet_id,
       COALESCE(bs.ticket_id, ''),
       COALESCE(bs.account_id, ''),
       COALESCE(bs.settlement_id, ''),
       COALESCE(bs.settlement_id, ''),
       bs.pool_id,
       bs.race_id,
       bs.payout::text,
       bs.refund::text,
       COALESCE(bs.currency, ''),
       to_char(bs.settled_at AT TIME ZONE 'UTC', 'YYYY-MM-DD\"T\"HH24:MI:SS\"Z\"')
FROM bet_settlement bs
WHERE bs.settled_at >= NOW() - INTERVAL '${OLDER_THAN_MINUTES} minutes'
  AND (bs.payout > 0 OR bs.refund > 0)
  ${settlement_filter}
ORDER BY bs.settled_at DESC
LIMIT ${LIMIT};"

  local settlements
  if ! settlements="$(run_scalar settlement_service "$settlement_sql")"; then
    printf 'Failed to query settlement_service.bet_settlement\n' >&2
    return 1
  fi

  local report_rows=""
  local mismatches=0
  local inspected=0

  if [[ -n "$settlements" ]]; then
    while IFS=$'\t' read -r bet_id ticket_id account_id settlement_id correlation_id pool_id race_id payout refund currency settled_at; do
      inspected=$((inspected + 1))
      local wallet_id
      wallet_id="$(run_scalar wallet_service "
SELECT wallet_id
FROM wallet
WHERE account_id = '$(sql_escape "$account_id")'
ORDER BY wallet_id
LIMIT 1;" || true)"

      local tx_rows=""
      if [[ -n "$wallet_id" ]]; then
        tx_rows="$(run_scalar wallet_service "
SELECT type, amount::text, to_char(occurred_at AT TIME ZONE 'UTC', 'YYYY-MM-DD\"T\"HH24:MI:SS\"Z\"')
FROM wallet_transaction
WHERE wallet_id = '$(sql_escape "$wallet_id")'
  AND reference_id = '$(sql_escape "$bet_id")'
ORDER BY occurred_at ASC;" || true)"
      fi

      local payout_count=0
      local refund_count=0
      local payout_match_count=0
      local refund_match_count=0
      local unexpected_count=0
      local actual_types=""

      if [[ -n "$tx_rows" ]]; then
        while IFS=$'\t' read -r tx_type tx_amount _tx_occurred_at; do
          if [[ -n "$actual_types" ]]; then
            actual_types="${actual_types},"
          fi
          actual_types="${actual_types}${tx_type}:${tx_amount}"
          case "$tx_type" in
            PAYOUT)
              payout_count=$((payout_count + 1))
              if [[ "$tx_amount" == "$payout" ]]; then
                payout_match_count=$((payout_match_count + 1))
              fi
              ;;
            REFUND)
              refund_count=$((refund_count + 1))
              if [[ "$tx_amount" == "$refund" ]]; then
                refund_match_count=$((refund_match_count + 1))
              fi
              ;;
            *)
              unexpected_count=$((unexpected_count + 1))
              ;;
          esac
        done <<< "$tx_rows"
      fi

      local expected_type="NONE"
      local expected_amount="0.00"
      local verdict="OK"
      local recommendation="NONE"
      local detail="matched"

      if [[ -z "$wallet_id" ]]; then
        verdict="MISMATCH"
        recommendation="CREATE_OR_FIX_WALLET_MAPPING"
        detail="wallet missing for accountId"
      elif awk "BEGIN { exit !($payout > 0) }"; then
        expected_type="PAYOUT"
        expected_amount="$payout"
        if [[ "$payout_count" -eq 0 ]]; then
          verdict="MISMATCH"
          recommendation="REPLAY_OR_TRACE_WALLET_CREDIT_REQUEST"
          detail="missing payout transaction"
        elif [[ "$payout_count" -gt 1 ]]; then
          verdict="MISMATCH"
          recommendation="INVESTIGATE_DUPLICATE_WALLET_SIDE_EFFECT"
          detail="duplicate payout transactions"
        elif [[ "$payout_match_count" -eq 0 ]]; then
          verdict="MISMATCH"
          recommendation="INVESTIGATE_AMOUNT_DIVERGENCE"
          detail="payout amount mismatch"
        fi
      elif awk "BEGIN { exit !($refund > 0) }"; then
        expected_type="REFUND"
        expected_amount="$refund"
        if [[ "$refund_count" -eq 0 ]]; then
          verdict="MISMATCH"
          recommendation="REPLAY_OR_TRACE_WALLET_REFUND_REQUEST"
          detail="missing refund transaction"
        elif [[ "$refund_count" -gt 1 ]]; then
          verdict="MISMATCH"
          recommendation="INVESTIGATE_DUPLICATE_WALLET_SIDE_EFFECT"
          detail="duplicate refund transactions"
        elif [[ "$refund_match_count" -eq 0 ]]; then
          verdict="MISMATCH"
          recommendation="INVESTIGATE_AMOUNT_DIVERGENCE"
          detail="refund amount mismatch"
        fi
      fi

      if [[ "$verdict" == "OK" && "$unexpected_count" -gt 0 ]]; then
        verdict="MISMATCH"
        recommendation="INSPECT_UNEXPECTED_REFERENCE_TRANSACTIONS"
        detail="unexpected transaction type(s) for bet reference"
      fi

      if [[ "$verdict" != "OK" ]]; then
        mismatches=$((mismatches + 1))
      fi

      report_rows+=$'\n'"$(
        python3 - "$bet_id" "$ticket_id" "$account_id" "$wallet_id" "$settlement_id" "$correlation_id" "$pool_id" "$race_id" "$expected_type" "$expected_amount" "$actual_types" "$verdict" "$recommendation" "$detail" "$settled_at" "$currency" <<'PY'
import json, sys
keys = [
    "betId","ticketId","accountId","walletId","settlementId","correlationId","poolId","raceId",
    "expectedType","expectedAmount","actualTransactions","verdict","recommendation","detail","settledAt","currency"
]
obj = {k: v for k, v in zip(keys, sys.argv[1:])}
print(json.dumps(obj, separators=(",", ":")))
PY
      )"
    done <<< "$settlements"
  fi

  local generated_at
  generated_at="$(date -u +"%Y-%m-%dT%H:%M:%SZ")"
  local strict_pass=true
  if [[ "$STRICT" == "1" && "$mismatches" -gt 0 ]]; then
    strict_pass=false
  fi

  python3 - "$generated_at" "$inspected" "$mismatches" "$STRICT" "$strict_pass" "$report_rows" > "$OUTPUT_PATH" <<'PY'
import json, sys
from decimal import Decimal, InvalidOperation
generated_at, inspected, mismatches, strict, strict_pass, rows = sys.argv[1:]
items = []
for line in rows.splitlines():
    line = line.strip()
    if not line:
        continue
    items.append(json.loads(line))

def amount_of(value: str) -> Decimal:
    try:
        return Decimal(value or "0")
    except (InvalidOperation, ValueError):
        return Decimal("0")

summary_by_pool = {}
totals = {
    "expectedPayoutAmount": "0",
    "expectedRefundAmount": "0",
    "actualPayoutAmount": "0",
    "actualRefundAmount": "0",
    "mismatchCount": 0,
}

def parse_actual_transactions(raw: str):
    if not raw:
        return []
    parsed = []
    for token in raw.split(","):
        token = token.strip()
        if not token or ":" not in token:
            continue
        tx_type, amount = token.split(":", 1)
        parsed.append((tx_type, amount_of(amount)))
    return parsed

for item in items:
    pool_id = item.get("poolId") or "UNKNOWN"
    pool = summary_by_pool.setdefault(pool_id, {
        "poolId": pool_id,
        "entries": 0,
        "expectedPayoutAmount": Decimal("0"),
        "expectedRefundAmount": Decimal("0"),
        "actualPayoutAmount": Decimal("0"),
        "actualRefundAmount": Decimal("0"),
        "mismatchCount": 0,
    })
    pool["entries"] += 1
    expected_type = item.get("expectedType")
    amount = amount_of(item.get("expectedAmount"))
    if expected_type == "PAYOUT":
        pool["expectedPayoutAmount"] += amount
        totals["expectedPayoutAmount"] = str(amount_of(totals["expectedPayoutAmount"]) + amount)
    elif expected_type == "REFUND":
        pool["expectedRefundAmount"] += amount
        totals["expectedRefundAmount"] = str(amount_of(totals["expectedRefundAmount"]) + amount)
    for tx_type, tx_amount in parse_actual_transactions(item.get("actualTransactions")):
        if tx_type == "PAYOUT":
            pool["actualPayoutAmount"] += tx_amount
            totals["actualPayoutAmount"] = str(amount_of(totals["actualPayoutAmount"]) + tx_amount)
        elif tx_type == "REFUND":
            pool["actualRefundAmount"] += tx_amount
            totals["actualRefundAmount"] = str(amount_of(totals["actualRefundAmount"]) + tx_amount)
    if item.get("verdict") != "OK":
        pool["mismatchCount"] += 1
        totals["mismatchCount"] += 1

summary_pool_rows = []
for pool in sorted(summary_by_pool.values(), key=lambda p: p["poolId"]):
    summary_pool_rows.append({
        "poolId": pool["poolId"],
        "entries": pool["entries"],
        "expectedPayoutAmount": str(pool["expectedPayoutAmount"]),
        "expectedRefundAmount": str(pool["expectedRefundAmount"]),
        "actualPayoutAmount": str(pool["actualPayoutAmount"]),
        "actualRefundAmount": str(pool["actualRefundAmount"]),
        "payoutDeltaAmount": str(pool["actualPayoutAmount"] - pool["expectedPayoutAmount"]),
        "refundDeltaAmount": str(pool["actualRefundAmount"] - pool["expectedRefundAmount"]),
        "mismatchCount": pool["mismatchCount"],
    })

totals["payoutDeltaAmount"] = str(amount_of(totals["actualPayoutAmount"]) - amount_of(totals["expectedPayoutAmount"]))
totals["refundDeltaAmount"] = str(amount_of(totals["actualRefundAmount"]) - amount_of(totals["expectedRefundAmount"]))

doc = {
    "generatedAt": generated_at,
    "inspectedCount": int(inspected),
    "mismatchCount": int(mismatches),
    "strict": strict == "1",
    "strictPass": strict_pass == "true",
    "totals": totals,
    "summaryByPool": summary_pool_rows,
    "items": items
}
print(json.dumps(doc, indent=2))
PY

  printf 'Settlement-Wallet reconciliation report\n'
  printf 'inspected=%s mismatches=%s strict=%s output=%s\n' "$inspected" "$mismatches" "$STRICT" "$OUTPUT_PATH"

  if [[ "$inspected" -eq 0 ]]; then
    printf 'No eligible settled bets in lookback window.\n'
  else
    printf '%-22s %-10s %-10s %-9s %-42s %s\n' "BET_ID" "EXPECTED" "VERDICT" "SETTLED?" "CORRELATION_ID" "RECOMMENDATION"
    printf '%-22s %-10s %-10s %-9s %-42s %s\n' "----------------------" "----------" "----------" "---------" "------------------------------------------" "--------------"
    python3 - "$OUTPUT_PATH" <<'PY'
import json, sys
doc = json.load(open(sys.argv[1], "r", encoding="utf-8"))
for item in doc.get("items", []):
    bet = item.get("betId", "")[:22]
    exp = item.get("expectedType", "")
    verdict = item.get("verdict", "")
    settled = "yes" if item.get("settledAt") else "no"
    corr = (item.get("correlationId") or "")[:42]
    rec = item.get("recommendation", "")
    print(f"{bet:<22} {exp:<10} {verdict:<10} {settled:<9} {corr:<42} {rec}")
PY
  fi

  if [[ "$STRICT" == "1" && "$mismatches" -gt 0 ]]; then
    return 2
  fi
  return 0
}

iteration=1
while true; do
  if run_once; then
    :
  else
    exit_code=$?
    if [[ "$WATCH_INTERVAL_SEC" -gt 0 && "$iteration" -lt "$ITERATIONS" ]]; then
      sleep "$WATCH_INTERVAL_SEC"
      iteration=$((iteration + 1))
      continue
    fi
    exit "$exit_code"
  fi

  if [[ "$WATCH_INTERVAL_SEC" -eq 0 || "$iteration" -ge "$ITERATIONS" ]]; then
    break
  fi
  sleep "$WATCH_INTERVAL_SEC"
  iteration=$((iteration + 1))
done
