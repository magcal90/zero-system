#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

THRESHOLD_SECONDS="${THRESHOLD_SECONDS:-180}"
WARN_ONLY=0
REPORT_PATH="${REPORT_PATH:-/tmp/event-info-freshness.json}"

usage() {
  cat <<'EOF'
Usage: ./scripts/check_eventinfo_projection_freshness.sh [--threshold-seconds N] [--warn-only] [--report PATH]

Checks event-info projection freshness using latest race/pool projection timestamps.
EOF
}

while [[ $# -gt 0 ]]; do
  case "$1" in
    --threshold-seconds)
      THRESHOLD_SECONDS="$2"
      shift 2
      ;;
    --warn-only)
      WARN_ONLY=1
      shift
      ;;
    --report)
      REPORT_PATH="$2"
      shift 2
      ;;
    --help|-h)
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

[[ "$THRESHOLD_SECONDS" =~ ^[0-9]+$ ]] || { echo "threshold must be non-negative integer" >&2; exit 1; }

if docker compose version >/dev/null 2>&1; then
  DOCKER_COMPOSE=(docker compose)
elif command -v docker-compose >/dev/null 2>&1; then
  DOCKER_COMPOSE=(docker-compose)
else
  echo "Missing docker compose" >&2
  exit 1
fi

compose() { "${DOCKER_COMPOSE[@]}" "$@"; }

if ! compose ps --services --filter status=running | grep -Fxq postgres; then
  if [[ "$WARN_ONLY" == "1" ]]; then
    echo "[WARN] postgres not running; skipping freshness check"
    exit 0
  fi
  echo "[FAIL] postgres not running" >&2
  exit 1
fi

read -r RACE_TS POOL_TS < <(
  compose exec -T postgres psql -U postgres -d event_info -A -t -F $'\t' -c "
SELECT
  COALESCE(to_char(MAX(updated_at) AT TIME ZONE 'UTC', 'YYYY-MM-DD\"T\"HH24:MI:SS\"Z\"'), ''),
  COALESCE(to_char(MAX(settlement_updated_at) AT TIME ZONE 'UTC', 'YYYY-MM-DD\"T\"HH24:MI:SS\"Z\"'), '')
FROM race_view rv
LEFT JOIN pool_view pv ON pv.race_id = rv.race_id;
" | tail -n 1
)

python3 - "$RACE_TS" "$POOL_TS" "$THRESHOLD_SECONDS" "$REPORT_PATH" <<'PY'
import json
import sys
from datetime import datetime, timezone

race_ts, pool_ts, threshold_s, report_path = sys.argv[1:]
threshold = int(threshold_s)
now = datetime.now(timezone.utc)

def parse(ts: str):
    if not ts:
        return None
    return datetime.fromisoformat(ts.replace("Z", "+00:00"))

race = parse(race_ts)
pool = parse(pool_ts)
latest = max([v for v in [race, pool] if v is not None], default=None)

if latest is None:
    age_seconds = None
    passed = False
else:
    age_seconds = int((now - latest).total_seconds())
    passed = age_seconds <= threshold

doc = {
    "check": "event-info-projection-freshness",
    "generatedAt": now.isoformat().replace("+00:00", "Z"),
    "thresholdSeconds": threshold,
    "latestRaceUpdatedAt": race_ts or None,
    "latestPoolSettlementUpdatedAt": pool_ts or None,
    "latestProjectionTimestamp": latest.isoformat().replace("+00:00", "Z") if latest else None,
    "freshnessLagSeconds": age_seconds,
    "pass": passed,
}
with open(report_path, "w", encoding="utf-8") as fh:
    json.dump(doc, fh, indent=2)
print(json.dumps(doc, indent=2))
print(f"[EVENTINFO-FRESHNESS] report={report_path}")
PY

if python3 - "$REPORT_PATH" <<'PY'
import json, sys
doc = json.load(open(sys.argv[1], "r", encoding="utf-8"))
raise SystemExit(0 if doc.get("pass") else 2)
PY
then
  echo "[PASS] Event-info projection freshness within SLO"
  exit 0
fi

if [[ "$WARN_ONLY" == "1" ]]; then
  echo "[WARN] Event-info projection freshness exceeded threshold"
  exit 0
fi

echo "[FAIL] Event-info projection freshness SLO breached" >&2
exit 2

