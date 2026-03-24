#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

WARN_COUNT="${OUTBOX_WARN_COUNT:-500}"
FAIL_COUNT="${OUTBOX_FAIL_COUNT:-2000}"
WARN_AGE_MINUTES="${OUTBOX_WARN_AGE_MINUTES:-30}"
FAIL_AGE_MINUTES="${OUTBOX_FAIL_AGE_MINUTES:-120}"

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

sql_scalar() {
  local db="$1"
  local sql="$2"
  compose exec -T postgres psql -U postgres -d "$db" -Atqc "$sql" | tr -d '[:space:]'
}

services=(
  "wagering:wagering"
  "pool:pool_service"
  "wallet:wallet_service"
  "settlement:settlement_service"
  "event:event_service"
  "dividend:dividend_service"
  "orchestrator:orchestrator"
)

echo "=== Outbox Backlog Health ==="
echo "Thresholds: warnCount>=${WARN_COUNT}, failCount>=${FAIL_COUNT}, warnAge>=${WARN_AGE_MINUTES}m, failAge>=${FAIL_AGE_MINUTES}m"

failures=0
warnings=0

for pair in "${services[@]}"; do
  service="${pair%%:*}"
  db="${pair##*:}"
  if ! compose exec -T postgres psql -U postgres -d "$db" -Atqc "select 1" >/dev/null 2>&1; then
    echo "[WARN] ${service} database ${db} not available; skipping"
    warnings=1
    continue
  fi
  if ! compose exec -T postgres psql -U postgres -d "$db" -Atqc "select 1 from information_schema.tables where table_name='outbox_event' limit 1" | grep -q 1; then
    echo "[WARN] ${service} has no outbox_event table; skipping"
    warnings=1
    continue
  fi

  count="$(sql_scalar "$db" "select count(*) from outbox_event;")"
  age_minutes="$(sql_scalar "$db" "select coalesce(extract(epoch from (now()-min(created_at)))/60,0)::int from outbox_event;")"

  if (( count >= FAIL_COUNT || age_minutes >= FAIL_AGE_MINUTES )); then
    echo "[FAIL] ${service}: count=${count} oldestAgeMinutes=${age_minutes}"
    failures=1
  elif (( count >= WARN_COUNT || age_minutes >= WARN_AGE_MINUTES )); then
    echo "[WARN] ${service}: count=${count} oldestAgeMinutes=${age_minutes}"
    warnings=1
  else
    echo "[PASS] ${service}: count=${count} oldestAgeMinutes=${age_minutes}"
  fi
done

if (( failures == 1 )); then
  exit 1
fi
if (( warnings == 1 )); then
  exit 0
fi

echo "[PASS] Outbox backlog checks passed."
