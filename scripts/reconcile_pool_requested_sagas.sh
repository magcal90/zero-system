#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

OLDER_THAN_MINUTES=15
LIMIT=20
REQUEST_ID=""
TICKET_ID=""
INT001_MODE=0
MARK_STALE=0

INT001_REQUEST_ID="req-int001-1"
INT001_TICKET_ID="ticket-int001-1"

usage() {
  cat <<'EOF'
Usage: ./scripts/reconcile_pool_requested_sagas.sh [options]

Report-only reconciliation helper for stale wagering sagas stuck in POOL_REQUESTED.

Options:
  --older-than-minutes N  Minimum age in minutes before a saga is reported (default: 15)
  --limit N               Maximum number of stale sagas to inspect (default: 20)
  --request-id ID         Restrict output to one wagering request
  --ticket-id ID          Restrict output to one wagering ticket
  --int001                Restrict output to the bounded INT-001 identifiers
  --mark-stale            Mark reported stale sagas with failure_reason marker (non-financial, no refund)
  --help                  Show this help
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

PSQL_BASE=(compose exec -T postgres psql -U postgres -v ON_ERROR_STOP=1 -P pager=off)

compose_running() {
  compose ps --status running "$1" >/dev/null 2>&1
}

sql_escape() {
  printf "%s" "$1" | sed "s/'/''/g"
}

run_scalar() {
  local db="$1"
  local sql="$2"
  "${PSQL_BASE[@]}" -d "$db" -Atqc "$sql"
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
    --request-id)
      [[ $# -ge 2 ]] || { printf 'Missing value for %s\n' "$1" >&2; exit 1; }
      REQUEST_ID="$2"
      shift 2
      ;;
    --ticket-id)
      [[ $# -ge 2 ]] || { printf 'Missing value for %s\n' "$1" >&2; exit 1; }
      TICKET_ID="$2"
      shift 2
      ;;
    --int001)
      INT001_MODE=1
      shift
      ;;
    --mark-stale)
      MARK_STALE=1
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

if [[ "$INT001_MODE" == "1" ]]; then
  REQUEST_ID="$INT001_REQUEST_ID"
  TICKET_ID="$INT001_TICKET_ID"
fi

require_cmd docker
require_cmd sed
compose_running postgres || { printf 'postgres container is not running\n' >&2; exit 1; }

request_filter=""
ticket_filter=""
if [[ -n "$REQUEST_ID" ]]; then
  request_filter="AND request_id = '$(sql_escape "$REQUEST_ID")'"
fi
if [[ -n "$TICKET_ID" ]]; then
  ticket_filter="AND ticket_id = '$(sql_escape "$TICKET_ID")'"
fi

stale_sql="
SELECT request_id,
       ticket_id,
       correlation_id,
       account_id,
       wallet_id,
       total_stake::text,
       COALESCE(
         EXTRACT(EPOCH FROM (NOW() - COALESCE(updated_at, wallet_debited_at, created_at)))::bigint / 60,
         0
       )::text AS age_minutes,
       COALESCE(to_char(wallet_debited_at AT TIME ZONE 'UTC', 'YYYY-MM-DD\"T\"HH24:MI:SS\"Z\"'), ''),
       COALESCE(to_char(updated_at AT TIME ZONE 'UTC', 'YYYY-MM-DD\"T\"HH24:MI:SS\"Z\"'), ''),
       COALESCE(to_char(created_at AT TIME ZONE 'UTC', 'YYYY-MM-DD\"T\"HH24:MI:SS\"Z\"'), '')
FROM wagering_bet_saga
WHERE status = 'POOL_REQUESTED'
  AND COALESCE(updated_at, wallet_debited_at, created_at) <= NOW() - INTERVAL '${OLDER_THAN_MINUTES} minutes'
  ${request_filter}
  ${ticket_filter}
ORDER BY COALESCE(updated_at, wallet_debited_at, created_at) ASC
LIMIT ${LIMIT};"

rows="$(run_scalar wagering "$stale_sql")"

printf 'Stale POOL_REQUESTED saga report\n'
printf 'Threshold: %s minutes\n' "$OLDER_THAN_MINUTES"
if [[ -n "$REQUEST_ID" ]]; then
  printf 'Filter requestId: %s\n' "$REQUEST_ID"
fi
if [[ -n "$TICKET_ID" ]]; then
  printf 'Filter ticketId: %s\n' "$TICKET_ID"
fi
printf '\n'

if [[ -z "$rows" ]]; then
  printf 'No stale POOL_REQUESTED sagas found.\n'
  exit 0
fi

printf '%-21s %-18s %-13s %-7s %-7s %-24s %s\n' \
  "REQUEST_ID" "TICKET_ID" "TICKET_STATUS" "AGE_M" "DEBITS" "RECOMMENDATION" "NEXT_STEP"
printf '%-21s %-18s %-13s %-7s %-7s %-24s %s\n' \
  "---------------------" "------------------" "-------------" "-------" "-------" "------------------------" "---------"

while IFS=$'\t' read -r request_id ticket_id _correlation_id _account_id wallet_id _total_stake age_minutes _wallet_debited_at _updated_at _created_at; do
  ticket_status="$(run_scalar wagering "
    SELECT COALESCE(status, '')
    FROM wagering_ticket
    WHERE ticket_id = '$(sql_escape "$ticket_id")'
    LIMIT 1;")"
  if [[ -z "$ticket_status" ]]; then
    ticket_status="MISSING"
  fi

  pending_count="$(run_scalar pool_service "
    SELECT COUNT(*)
    FROM pool_pending_bet
    WHERE ticket_id = '$(sql_escape "$ticket_id")';")"

  debit_count="$(run_scalar wallet_service "
    SELECT COUNT(*)
    FROM wallet_transaction
    WHERE wallet_id = '$(sql_escape "$wallet_id")'
      AND reference_id = '$(sql_escape "$ticket_id")'
      AND type = 'DEBIT';")"

  recommendation=""
  next_step=""

  if [[ "$ticket_status" != "PENDING" && "$ticket_status" != "MISSING" ]]; then
    recommendation="INVESTIGATE_STATE_DRIFT"
    next_step="ticket already ${ticket_status}; inspect wagering consumers before refund"
  elif [[ "$debit_count" -eq 0 ]]; then
    recommendation="TRACE_WALLET_FIRST"
    next_step="no wallet debit found; inspect zero.wallet.evt.v1 and wallet DLQ"
  elif [[ "$pending_count" -gt 0 ]]; then
    recommendation="TRACE_POOL_BACKLOG"
    next_step="bet still pending in pool; inspect pool consumer/backlog, not refund"
  else
    recommendation="REPLAY_OR_TRACE_FIRST"
    next_step="wallet debited and pool pending row gone; inspect/replay zero.pool.evt.v1(.dlq) before refund"
  fi

  printf '%-21s %-18s %-13s %-7s %-7s %-24s %s\n' \
    "$request_id" \
    "$ticket_id" \
    "$ticket_status" \
    "$age_minutes" \
    "$debit_count" \
    "$recommendation" \
    "$next_step"
done <<< "$rows"

if [[ "$MARK_STALE" == "1" ]]; then
  marker_stamp="$(date -u +"%Y-%m-%dT%H:%M:%SZ")"
  update_sql="
WITH stale AS (
  SELECT request_id
  FROM wagering_bet_saga
  WHERE status = 'POOL_REQUESTED'
    AND COALESCE(updated_at, wallet_debited_at, created_at) <= NOW() - INTERVAL '${OLDER_THAN_MINUTES} minutes'
    ${request_filter}
    ${ticket_filter}
  LIMIT ${LIMIT}
)
UPDATE wagering_bet_saga saga
SET failure_reason = COALESCE(failure_reason, 'STALE_POOL_REQUESTED:REPORT_ONLY:${marker_stamp}')
FROM stale
WHERE saga.request_id = stale.request_id
RETURNING saga.request_id;"
  marked="$(run_scalar wagering "$update_sql" || true)"
  if [[ -n "$marked" ]]; then
    printf '\nApplied stale markers (report-only):\n%s\n' "$marked"
  else
    printf '\nNo stale marker updates applied.\n'
  fi
fi

marker_sql="
SELECT COALESCE(failure_reason, 'UNSET') AS marker, COUNT(*)
FROM wagering_bet_saga
WHERE failure_reason LIKE 'STALE_POOL_REQUESTED:%'
GROUP BY COALESCE(failure_reason, 'UNSET')
ORDER BY marker;"
marker_rows="$(run_scalar wagering "$marker_sql")"
if [[ -n "$marker_rows" ]]; then
  printf '\nStale marker summary:\n'
  while IFS=$'\t' read -r marker count; do
    [[ -n "$marker" ]] || continue
    printf '  - %s = %s\n' "$marker" "$count"
  done <<< "$marker_rows"
fi

cat <<'EOF'

Interpretation:
- REPLAY_OR_TRACE_FIRST: treat this as a likely downstream-consumer or DLQ problem. Do not refund automatically.
- TRACE_POOL_BACKLOG: the pool request is still pending; inspect pool-side processing before any compensation.
- TRACE_WALLET_FIRST: the saga says POOL_REQUESTED but no matching debit was found; inspect wallet processing and consumer state.
- INVESTIGATE_STATE_DRIFT: the ticket moved beyond PENDING while the saga did not; reconcile wagering state before money movement.
EOF
