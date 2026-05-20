#!/usr/bin/env bash

set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

required_cmds=(docker grep)
for cmd in "${required_cmds[@]}"; do
  if ! command -v "$cmd" >/dev/null 2>&1; then
    echo "[SETTLEMENT-RESULTING-CUTOVER][FAIL] missing required command: $cmd" >&2
    exit 1
  fi
done

if docker compose version >/dev/null 2>&1; then
  DOCKER_COMPOSE=(docker compose)
elif command -v docker-compose >/dev/null 2>&1; then
  DOCKER_COMPOSE=(docker-compose)
else
  echo "[SETTLEMENT-RESULTING-CUTOVER][FAIL] missing required command: docker compose or docker-compose" >&2
  exit 1
fi

compose() {
  "${DOCKER_COMPOSE[@]}" "$@"
}

query_settlement() {
  local sql="$1"
  compose exec -T postgres psql \
    -U postgres \
    -d settlement_service \
    -v ON_ERROR_STOP=1 \
    -tAc "$sql" | tr -d '[:space:]'
}

table_exists() {
  local table_name="$1"
  query_settlement "select exists (
    select 1
      from information_schema.tables
     where table_schema = 'public'
       and table_name = '${table_name}'
  );" | grep -qx t
}

container_env_value() {
  local service="$1"
  local name="$2"
  compose exec -T "$service" printenv "$name" 2>/dev/null | tr -d '[:space:]' || true
}

echo "[SETTLEMENT-RESULTING-CUTOVER] Checking settlement resulting cutover mode..."

publisher_enabled="$(container_env_value settlement-service ZERO_SETTLEMENT_RESULTING_PUBLISHER_ENABLED)"
if [[ "${publisher_enabled,,}" != "true" ]]; then
  echo "[SETTLEMENT-RESULTING-CUTOVER][FAIL] settlement publisher flag must be true, got '${publisher_enabled:-unset}'" >&2
  exit 1
fi

dividend_status="$(compose ps --filter status=running --services | grep -x dividend-service || true)"
if [[ -n "$dividend_status" ]]; then
  echo "[SETTLEMENT-RESULTING-CUTOVER][FAIL] dividend-service must not run during cutover proof" >&2
  exit 1
fi

for table_name in \
  settlement_resulting_pool_snapshot \
  settlement_resulting_race_result \
  settlement_resulting_dividend_declaration \
  outbox_event \
  bet_settlement; do
  if ! table_exists "$table_name"; then
    echo "[SETTLEMENT-RESULTING-CUTOVER][FAIL] missing Settlement table: $table_name" >&2
    exit 1
  fi
done

snapshot_count="$(query_settlement "select count(*) from settlement_resulting_pool_snapshot;")"
race_result_count="$(query_settlement "select count(*) from settlement_resulting_race_result;")"
declaration_marker_count="$(query_settlement "select count(*) from settlement_resulting_dividend_declaration;")"
settlement_dividend_outbox_count="$(query_settlement "select count(*) from outbox_event where event_type = 'betting.dividend.declared.v1' and topic = 'zero.dividend.evt.v1';")"
bet_settlement_count="$(query_settlement "select count(*) from bet_settlement;")"

if (( snapshot_count < 1 )); then
  echo "[SETTLEMENT-RESULTING-CUTOVER][FAIL] no pool snapshots captured by Settlement resulting consumers" >&2
  exit 1
fi

if (( race_result_count < 1 )); then
  echo "[SETTLEMENT-RESULTING-CUTOVER][FAIL] no race results captured by Settlement resulting consumers" >&2
  exit 1
fi

if (( declaration_marker_count < 1 )); then
  echo "[SETTLEMENT-RESULTING-CUTOVER][FAIL] Settlement did not mark any dividend declaration" >&2
  exit 1
fi

if (( settlement_dividend_outbox_count < 1 )); then
  echo "[SETTLEMENT-RESULTING-CUTOVER][FAIL] Settlement did not outbox betting.dividend.declared.v1 to zero.dividend.evt.v1" >&2
  exit 1
fi

if (( bet_settlement_count < 1 )); then
  echo "[SETTLEMENT-RESULTING-CUTOVER][FAIL] no bet settlement records found after Settlement-published dividend" >&2
  exit 1
fi

echo "[SETTLEMENT-RESULTING-CUTOVER][PASS] snapshots=${snapshot_count} raceResults=${race_result_count} declarations=${declaration_marker_count} dividendOutbox=${settlement_dividend_outbox_count} betSettlements=${bet_settlement_count}"
