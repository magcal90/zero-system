#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

IDENTIFIER="${1:-}"
INT001_MODE=0

if [[ "$IDENTIFIER" == "--int001" ]]; then
  INT001_MODE=1
  IDENTIFIER=""
fi

INT001_ACCOUNT_ID="acct-int001-1"
INT001_WALLET_ID="acct-int001-1"
INT001_POOL_ID="${INT001_POOL_ID:-}"
INT001_BET_ID="bet-int001-1"
INT001_TICKET_ID="ticket-int001-1"
INT001_REQUEST_ID="req-int001-1"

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

PSQL_BASE=(compose exec -T postgres psql -U postgres -v ON_ERROR_STOP=1 -P pager=off)

compose_running() {
  compose ps --status running "$1" >/dev/null 2>&1
}

table_exists() {
  local db="$1"
  local table="$2"
  if ! db_exists "$db"; then
    return 1
  fi
  "${PSQL_BASE[@]}" -d "$db" -Atqc \
    "SELECT EXISTS (
       SELECT 1
       FROM information_schema.tables
       WHERE table_schema = 'public' AND table_name = '$table'
     );" | grep -qx 't'
}

db_exists() {
  local db="$1"
  "${PSQL_BASE[@]}" -d postgres -Atqc \
    "SELECT EXISTS (SELECT 1 FROM pg_database WHERE datname = '$db');" | grep -qx 't'
}

run_query() {
  local title="$1"
  local db="$2"
  local sql="$3"
  printf '\n=== %s (%s) ===\n' "$title" "$db"
  "${PSQL_BASE[@]}" -d "$db" -c "$sql"
}

count_query() {
  local db="$1"
  local sql="$2"
  "${PSQL_BASE[@]}" -d "$db" -Atqc "$sql"
}

resolve_int001_pool_id() {
  local resolved=""

  if [[ -n "$INT001_POOL_ID" ]]; then
    return 0
  fi

  if table_exists settlement_service "bet_settlement"; then
    resolved="$(count_query settlement_service \
      "SELECT COALESCE(MAX(pool_id::text), '') FROM bet_settlement WHERE bet_id = '$INT001_BET_ID';")"
    if [[ -n "$resolved" ]]; then
      INT001_POOL_ID="$resolved"
      return 0
    fi
  fi

  if table_exists pool_service "pool_pending_bet"; then
    resolved="$(count_query pool_service \
      "SELECT COALESCE(MAX(payload::json->>'poolId'), '') FROM pool_pending_bet WHERE bet_id = '$INT001_BET_ID' OR payload::text LIKE '%$INT001_BET_ID%';")"
    if [[ -n "$resolved" ]]; then
      INT001_POOL_ID="$resolved"
      return 0
    fi
  fi

  if table_exists pool_service "pool_definition"; then
    resolved="$(count_query pool_service \
      "SELECT COALESCE(MAX(pool_id::text), '') FROM pool_definition WHERE updated_at = (SELECT MAX(updated_at) FROM pool_definition);")"
    if [[ -n "$resolved" ]]; then
      INT001_POOL_ID="$resolved"
      return 0
    fi
  fi
}

status_line() {
  local label="$1"
  local status="$2"
  local detail="${3:-}"
  if [[ "$status" == "PASS" ]]; then
    printf '[PASS] %s' "$label"
  else
    printf '[FAIL] %s' "$label"
  fi
  if [[ -n "$detail" ]]; then
    printf ' - %s' "$detail"
  fi
  printf '\n'
}

int001_identifiers_present() {
  local c

  if table_exists wagering "wagering_ticket"; then
    c="$(count_query wagering "SELECT COUNT(*) FROM wagering_ticket WHERE ticket_id = '$INT001_TICKET_ID' OR request_id = '$INT001_REQUEST_ID' OR account_id = '$INT001_ACCOUNT_ID';")"
    if [[ "$c" -gt 0 ]]; then
      return 0
    fi
  fi

  if table_exists wagering "outbox_event"; then
    c="$(count_query wagering "SELECT COUNT(*) FROM outbox_event WHERE payload LIKE '%$INT001_BET_ID%' OR payload LIKE '%$INT001_REQUEST_ID%' OR payload LIKE '%$INT001_ACCOUNT_ID%';")"
    if [[ "$c" -gt 0 ]]; then
      return 0
    fi
  fi

  if table_exists settlement_service "bet_settlement"; then
    c="$(count_query settlement_service "SELECT COUNT(*) FROM bet_settlement WHERE bet_id = '$INT001_BET_ID';")"
    if [[ "$c" -gt 0 ]]; then
      return 0
    fi
  fi

  if table_exists wallet_service "wallet_transaction"; then
    c="$(count_query wallet_service "SELECT COUNT(*) FROM wallet_transaction WHERE wallet_id = '$INT001_WALLET_ID' OR reference_id = '$INT001_BET_ID' OR reference_id = '$INT001_TICKET_ID';")"
    if [[ "$c" -gt 0 ]]; then
      return 0
    fi
  fi

  return 1
}

debug_wagering() {
  table_exists wagering "wagering_ticket" && run_query \
    "Recent wagering tickets" wagering \
    "SELECT ticket_id, request_id, correlation_id, account_id, status, created_at
     FROM wagering_ticket
     ORDER BY created_at DESC
     LIMIT 10;"

  table_exists wagering "wagering_bet_saga" && run_query \
    "Recent wagering sagas" wagering \
    "SELECT request_id, ticket_id, correlation_id, account_id, status, total_stake, updated_at
     FROM wagering_bet_saga
     ORDER BY updated_at DESC NULLS LAST
     LIMIT 10;"

  table_exists wagering "outbox_event" && run_query \
    "Wagering outbox" wagering \
    "SELECT aggregate_id, event_type, topic, created_at
     FROM outbox_event
     ORDER BY created_at DESC
     LIMIT 10;"
}

debug_pool() {
  table_exists pool_service "pool_definition" && run_query \
    "Pool definitions" pool_service \
    "SELECT pool_id, race_id, pool_type, status, updated_at
     FROM pool_definition
     ORDER BY updated_at DESC
     LIMIT 10;"

  table_exists pool_service "pool_ledger" && run_query \
    "Pool ledger" pool_service \
    "SELECT pool_id, total_stake, status, total_bets, updated_at
     FROM pool_ledger
     ORDER BY updated_at DESC
     LIMIT 10;"

  table_exists pool_service "pool_pending_bet" && run_query \
    "Pending pool bets" pool_service \
    "SELECT bet_id, created_at
     FROM pool_pending_bet
     ORDER BY created_at DESC
     LIMIT 10;"

  table_exists pool_service "outbox_event" && run_query \
    "Pool outbox" pool_service \
    "SELECT aggregate_id, event_type, topic, created_at
     FROM outbox_event
     ORDER BY created_at DESC
     LIMIT 10;"
}

debug_settlement() {
  table_exists settlement_service "settlement_summary" && run_query \
    "Settlement summaries" settlement_service \
    "SELECT settlement_id, pool_id, total_payout, total_bets, completed_at
     FROM settlement_summary
     ORDER BY completed_at DESC
     LIMIT 10;"

  table_exists settlement_service "bet_settlement" && run_query \
    "Bet settlements" settlement_service \
    "SELECT settlement_id, bet_id, pool_id, status, payout, refund, settled_at
     FROM bet_settlement
     ORDER BY settled_at DESC
     LIMIT 10;"

  table_exists settlement_service "outbox_event" && run_query \
    "Settlement outbox" settlement_service \
    "SELECT aggregate_id, event_type, topic, created_at
     FROM outbox_event
     ORDER BY created_at DESC
     LIMIT 10;"
}

debug_wallet() {
  table_exists wallet_service "wallet" && run_query \
    "Wallet balances" wallet_service \
    "SELECT wallet_id, account_id, currency, balance
     FROM wallet
     ORDER BY wallet_id
     LIMIT 10;"

  table_exists wallet_service "wallet_transaction" && run_query \
    "Wallet transactions" wallet_service \
    "SELECT transaction_id, wallet_id, type, amount, balance_after, reference_id, occurred_at
     FROM wallet_transaction
     ORDER BY occurred_at DESC
     LIMIT 10;"

  table_exists wallet_service "wallet_receivable" && run_query \
    "Wallet receivables" wallet_service \
    "SELECT receivable_id,
            wallet_id,
            status,
            remaining_amount,
            created_at,
            settled_at,
            COALESCE(settled_at, created_at) AS activity_at
     FROM wallet_receivable
     ORDER BY COALESCE(settled_at, created_at) DESC, created_at DESC
     LIMIT 10;"

  table_exists wallet_service "outbox_event" && run_query \
    "Wallet outbox" wallet_service \
    "SELECT aggregate_id, event_type, topic, created_at
     FROM outbox_event
     ORDER BY created_at DESC
     LIMIT 10;"
}

debug_orchestrator() {
  if table_exists orchestrator "workflow"; then
    run_query \
      "Orchestrator workflows" orchestrator \
      "SELECT workflow_id, bet_id, total_legs, current_leg, status, failure_reason, updated_at
       FROM workflow
       ORDER BY updated_at DESC
       LIMIT 20;"
  else
    printf '\n=== Orchestrator workflows (orchestrator) ===\n'
    printf 'Skipping: orchestrator database/table not present in this runtime profile.\n'
  fi
}

debug_identifier() {
  local id="$1"
  printf '\n=== Identifier Trace: %s ===\n' "$id"

  table_exists wagering "wagering_ticket" && run_query \
    "Matching wagering tickets" wagering \
    "SELECT ticket_id, request_id, correlation_id, account_id, status, created_at
     FROM wagering_ticket
     WHERE ticket_id = '$id' OR request_id = '$id' OR correlation_id = '$id'
     ORDER BY created_at DESC;"

  table_exists wagering "wagering_bet_saga" && run_query \
    "Matching wagering sagas" wagering \
    "SELECT request_id, ticket_id, correlation_id, account_id, wallet_id, status, updated_at
     FROM wagering_bet_saga
     WHERE request_id = '$id' OR ticket_id = '$id' OR correlation_id = '$id'
     ORDER BY updated_at DESC NULLS LAST;"

  table_exists pool_service "pool_pending_bet" && run_query \
    "Matching pool pending bets" pool_service \
    "SELECT bet_id, created_at, payload
     FROM pool_pending_bet
     WHERE bet_id = '$id' OR payload LIKE '%$id%'
     ORDER BY created_at DESC;"

  table_exists settlement_service "bet_settlement" && run_query \
    "Matching bet settlements" settlement_service \
    "SELECT settlement_id, bet_id, pool_id, status, payout, refund, settled_at
     FROM bet_settlement
     WHERE bet_id = '$id' OR settlement_id = '$id' OR pool_id = '$id'
     ORDER BY settled_at DESC;"

  table_exists wallet_service "wallet_transaction" && run_query \
    "Matching wallet transactions" wallet_service \
    "SELECT transaction_id, wallet_id, type, amount, balance_after, reference_id, occurred_at
     FROM wallet_transaction
     WHERE transaction_id = '$id' OR wallet_id = '$id' OR reference_id = '$id'
     ORDER BY occurred_at DESC;"

  table_exists wallet_service "outbox_event" && run_query \
    "Matching wallet outbox rows" wallet_service \
    "SELECT aggregate_id, event_type, topic, created_at, payload
     FROM outbox_event
     WHERE aggregate_id = '$id' OR payload LIKE '%$id%'
     ORDER BY created_at DESC;"

  table_exists orchestrator "workflow" && run_query \
    "Matching orchestrator workflows" orchestrator \
    "SELECT workflow_id, bet_id, total_legs, current_leg, status, failure_reason, updated_at
     FROM workflow
     WHERE workflow_id::text = '$id' OR bet_id::text = '$id'
     ORDER BY updated_at DESC;"

  return 0
}

debug_int001_summary() {
  printf '\n=== INT-001 Summary ===\n'
  if ! int001_identifiers_present; then
    printf '[SKIP] INT-001 summary not applicable: no INT-001 identifiers found in current runtime dataset.\n'
    return 0
  fi
  resolve_int001_pool_id

  if table_exists wagering "wagering_ticket"; then
    local ticket_count
    ticket_count="$(count_query wagering "SELECT COUNT(*) FROM wagering_ticket WHERE ticket_id = '$INT001_TICKET_ID' OR request_id = '$INT001_REQUEST_ID';")"
    if [[ "$ticket_count" -gt 0 ]]; then
      status_line "Wagering ticket recorded" PASS "ticketId=$INT001_TICKET_ID count=$ticket_count"
    else
      status_line "Wagering ticket recorded" FAIL "ticketId=$INT001_TICKET_ID"
    fi
  fi

  if table_exists pool_service "pool_definition"; then
    local pool_count
    pool_count="$(count_query pool_service "SELECT COUNT(*) FROM pool_definition WHERE pool_id = '$INT001_POOL_ID';")"
    if [[ -n "$INT001_POOL_ID" && "$pool_count" -gt 0 ]]; then
      status_line "Pool definition recorded" PASS "poolId=$INT001_POOL_ID"
    else
      status_line "Pool definition recorded" FAIL "poolId=${INT001_POOL_ID:-unknown}"
    fi
  fi

  if table_exists settlement_service "settlement_summary"; then
    local settlement_count
    settlement_count="$(count_query settlement_service "SELECT COUNT(*) FROM settlement_summary WHERE pool_id = '$INT001_POOL_ID';")"
    if [[ -n "$INT001_POOL_ID" && "$settlement_count" -gt 0 ]]; then
      status_line "Settlement summary recorded" PASS "poolId=$INT001_POOL_ID count=$settlement_count"
    else
      status_line "Settlement summary recorded" FAIL "poolId=${INT001_POOL_ID:-unknown}"
    fi
  fi

  if table_exists wallet_service "wallet"; then
    local wallet_count
    wallet_count="$(count_query wallet_service "SELECT COUNT(*) FROM wallet WHERE wallet_id = '$INT001_WALLET_ID' AND account_id = '$INT001_ACCOUNT_ID';")"
    if [[ "$wallet_count" -gt 0 ]]; then
      status_line "Wallet exists" PASS "walletId=$INT001_WALLET_ID"
    else
      status_line "Wallet exists" FAIL "walletId=$INT001_WALLET_ID"
    fi
  fi

  if table_exists wallet_service "wallet_transaction"; then
    local debit_count
    local credit_count
    debit_count="$(count_query wallet_service "SELECT COUNT(*) FROM wallet_transaction WHERE wallet_id = '$INT001_WALLET_ID' AND type = 'DEBIT';")"
    credit_count="$(count_query wallet_service "SELECT COUNT(*) FROM wallet_transaction WHERE wallet_id = '$INT001_WALLET_ID' AND type IN ('CREDIT', 'PAYOUT');")"
    if [[ "$debit_count" -gt 0 ]]; then
      status_line "Wallet debit observed" PASS "count=$debit_count"
    else
      status_line "Wallet debit observed" FAIL "walletId=$INT001_WALLET_ID"
    fi
    if [[ "$credit_count" -gt 0 ]]; then
      status_line "Wallet payout observed" PASS "count=$credit_count"
    else
      status_line "Wallet payout observed" FAIL "walletId=$INT001_WALLET_ID"
    fi
  fi

  if table_exists settlement_service "outbox_event"; then
    local outbox_count
    outbox_count="$(count_query settlement_service "SELECT COUNT(*) FROM outbox_event WHERE aggregate_id = '$INT001_POOL_ID' OR payload LIKE '%$INT001_BET_ID%';")"
    if [[ "$outbox_count" -gt 0 ]]; then
      status_line "Settlement outbox activity observed" PASS "count=$outbox_count"
    else
      status_line "Settlement outbox activity observed" FAIL "betId=$INT001_BET_ID"
    fi
  fi
}

main() {
  require_cmd docker

  if ! compose_running postgres; then
    printf 'Postgres is not running; start the compose stack first.\n' >&2
    exit 1
  fi

  debug_wagering
  debug_pool
  debug_settlement
  debug_wallet
  debug_orchestrator

  if [[ "$INT001_MODE" == "1" ]]; then
    debug_int001_summary
    debug_identifier "$INT001_BET_ID"
    debug_identifier "$INT001_REQUEST_ID"
  fi

  if [[ -n "$IDENTIFIER" ]]; then
    debug_identifier "$IDENTIFIER"
  fi
}

main "$@"
