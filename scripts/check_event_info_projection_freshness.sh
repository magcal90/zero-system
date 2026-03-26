#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

MODE="warn"
THRESHOLD_SECONDS="${EVENT_INFO_FRESHNESS_THRESHOLD_SECONDS:-120}"
OUTPUT_JSON="${EVENT_INFO_FRESHNESS_OUTPUT:-/tmp/event-info-freshness-summary.json}"

usage() {
  cat <<'EOF'
Usage: ./scripts/check_event_info_projection_freshness.sh [--warn-only|--strict] [--threshold-seconds N] [--output PATH]

Measures event-info projection freshness from EVENT_INFO.RACE_VIEW.UPDATED_AT.
EOF
}

while [[ $# -gt 0 ]]; do
  case "$1" in
    --warn-only)
      MODE="warn"
      shift
      ;;
    --strict)
      MODE="strict"
      shift
      ;;
    --threshold-seconds)
      THRESHOLD_SECONDS="$2"
      shift 2
      ;;
    --output)
      OUTPUT_JSON="$2"
      shift 2
      ;;
    -h|--help)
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

if docker compose version >/dev/null 2>&1; then
  DOCKER_COMPOSE=(docker compose)
elif command -v docker-compose >/dev/null 2>&1; then
  DOCKER_COMPOSE=(docker-compose)
else
  echo "[FAIL] docker compose is required"
  exit 1
fi

compose() {
  "${DOCKER_COMPOSE[@]}" "$@"
}

running_service() {
  compose ps --services --filter status=running | grep -Fxq "$1"
}

if ! running_service postgres; then
  if [[ "$MODE" == "strict" ]]; then
    echo "[FAIL] postgres is not running; cannot evaluate event-info projection freshness"
    exit 1
  fi
  echo "[WARN] postgres is not running; skipping event-info projection freshness"
  exit 0
fi

query_result="$(
  compose exec -T postgres psql -U postgres -d event_info -A -t -F $'\t' -v ON_ERROR_STOP=1 \
    -c "SELECT
          COUNT(*)::bigint,
          COALESCE(EXTRACT(EPOCH FROM (NOW() AT TIME ZONE 'UTC' - MAX(\"UPDATED_AT\")))::bigint, -1),
          COALESCE(to_char(MAX(\"UPDATED_AT\") AT TIME ZONE 'UTC', 'YYYY-MM-DD\"T\"HH24:MI:SS\"Z\"'), '')
        FROM \"RACE_VIEW\";" 2>/tmp/event-info-freshness.err || true
)"

if [[ -z "$query_result" ]]; then
  if [[ "$MODE" == "strict" ]]; then
    echo "[FAIL] could not query event_info.RACE_VIEW (see /tmp/event-info-freshness.err)"
    exit 1
  fi
  echo "[WARN] could not query event_info.RACE_VIEW (see /tmp/event-info-freshness.err)"
  exit 0
fi

IFS=$'\t' read -r row_count lag_seconds latest_updated_at <<<"$query_result"
row_count="${row_count:-0}"
lag_seconds="${lag_seconds:--1}"
latest_updated_at="${latest_updated_at:-}"

status="PASS"
message="projection freshness within threshold"

if [[ "$row_count" == "0" || "$lag_seconds" == "-1" ]]; then
  status="WARN"
  message="no projection rows available"
elif (( lag_seconds > THRESHOLD_SECONDS )); then
  status="FAIL"
  message="projection lag exceeds threshold"
fi

python3 - "$status" "$message" "$row_count" "$lag_seconds" "$latest_updated_at" "$THRESHOLD_SECONDS" "$MODE" > "$OUTPUT_JSON" <<'PY'
import json
import sys
from datetime import datetime, timezone

status, message, row_count, lag_seconds, latest_updated_at, threshold, mode = sys.argv[1:]
doc = {
    "generatedAt": datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"),
    "status": status,
    "mode": mode,
    "thresholdSeconds": int(threshold),
    "rowCount": int(row_count),
    "lagSeconds": int(lag_seconds),
    "latestUpdatedAt": latest_updated_at or None,
    "message": message,
}
print(json.dumps(doc, indent=2))
PY

echo "[INFO] event-info freshness summary: $OUTPUT_JSON"

if [[ "$status" == "FAIL" && "$MODE" == "strict" ]]; then
  echo "[FAIL] ${message} (lag=${lag_seconds}s threshold=${THRESHOLD_SECONDS}s)"
  exit 1
fi

if [[ "$status" == "FAIL" ]]; then
  echo "[WARN] ${message} (lag=${lag_seconds}s threshold=${THRESHOLD_SECONDS}s)"
  exit 0
fi

if [[ "$status" == "WARN" ]]; then
  if [[ "$MODE" == "strict" ]]; then
    echo "[FAIL] ${message}"
    exit 1
  fi
  echo "[WARN] ${message}"
  exit 0
fi

echo "[PASS] ${message} (lag=${lag_seconds}s threshold=${THRESHOLD_SECONDS}s)"
