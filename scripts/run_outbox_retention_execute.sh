#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

DRY_RUN=1
OLDER_THAN_HOURS="${OLDER_THAN_HOURS:-168}"

usage() {
  cat <<'EOF'
Usage: ./scripts/run_outbox_retention_execute.sh [--execute] [--older-than-hours N]
EOF
}

while [[ $# -gt 0 ]]; do
  case "$1" in
    --execute)
      DRY_RUN=0
      shift
      ;;
    --older-than-hours)
      OLDER_THAN_HOURS="$2"
      shift 2
      ;;
    --help|-h)
      usage
      exit 0
      ;;
    *)
      echo "Unknown argument: $1" >&2
      exit 1
      ;;
  esac
done

declare -a DBS=("event_service" "wagering" "pool_service" "dividend_service" "settlement_service" "wallet_service" "notification" "orchestrator")
declare -a TABLES=("outbox_message" "outbox_event")

run_sql() {
  local db="$1"
  local sql="$2"
  docker compose exec -T postgres psql -U postgres -d "$db" -At -F $'\t' -c "$sql"
}

echo "outbox_retention dry_run=${DRY_RUN} older_than_hours=${OLDER_THAN_HOURS}"
for db in "${DBS[@]}"; do
  for table in "${TABLES[@]}"; do
    exists="$(run_sql "$db" "SELECT to_regclass('public.${table}') IS NOT NULL;" 2>/dev/null || true)"
    [[ "$exists" == "t" ]] || continue
    count_before="$(run_sql "$db" "SELECT count(*) FROM ${table};" 2>/dev/null || echo 0)"
    if [[ "$DRY_RUN" -eq 1 ]]; then
      old_count="$(run_sql "$db" "SELECT count(*) FROM ${table} WHERE created_at < NOW() - INTERVAL '${OLDER_THAN_HOURS} hours';" 2>/dev/null || echo 0)"
      echo "[DRY-RUN] db=${db} table=${table} total=${count_before} deletable=${old_count}"
    else
      deleted="$(run_sql "$db" "WITH d AS (DELETE FROM ${table} WHERE created_at < NOW() - INTERVAL '${OLDER_THAN_HOURS} hours' RETURNING 1) SELECT count(*) FROM d;" 2>/dev/null || echo 0)"
      count_after="$(run_sql "$db" "SELECT count(*) FROM ${table};" 2>/dev/null || echo 0)"
      echo "[EXECUTE] db=${db} table=${table} before=${count_before} deleted=${deleted} after=${count_after}"
    fi
  done
done

