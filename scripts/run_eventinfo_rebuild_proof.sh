#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

EXECUTE=0
TIMEOUT_SECONDS="${TIMEOUT_SECONDS:-120}"
REPORT_PATH="${REPORT_PATH:-/tmp/event-info-rebuild-proof.json}"

usage() {
  cat <<'EOF'
Usage: ./scripts/run_eventinfo_rebuild_proof.sh [--execute] [--timeout-seconds N] [--report PATH]

Dry-run by default. --execute performs:
  1) snapshot event-info projection state
  2) truncate projection tables
  3) reset event-info consumer group offsets to earliest
  4) restart event-info-service and wait for projection rebuild
  5) compare before/after parity summary
EOF
}

while [[ $# -gt 0 ]]; do
  case "$1" in
    --execute)
      EXECUTE=1
      shift
      ;;
    --timeout-seconds)
      TIMEOUT_SECONDS="$2"
      shift 2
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

if docker compose version >/dev/null 2>&1; then
  DOCKER_COMPOSE=(docker compose)
elif command -v docker-compose >/dev/null 2>&1; then
  DOCKER_COMPOSE=(docker-compose)
else
  echo "Missing docker compose" >&2
  exit 1
fi
compose() { "${DOCKER_COMPOSE[@]}" "$@"; }

required=(postgres kafka event-info-service)
for svc in "${required[@]}"; do
  compose ps --services --filter status=running | grep -Fxq "$svc" || {
    echo "Service not running: $svc" >&2
    exit 1
  }
done

snapshot_sql=$'SELECT COALESCE(COUNT(*),0)::text FROM race_view;\nSELECT COALESCE(COUNT(*),0)::text FROM pool_view;\n'
before_counts="$(compose exec -T postgres psql -U postgres -d event_info -A -t -F $'\t' -c "$snapshot_sql" | tr -d '\r')"
before_race="$(printf '%s\n' "$before_counts" | sed -n '1p')"
before_pool="$(printf '%s\n' "$before_counts" | sed -n '2p')"

if [[ "$EXECUTE" == "1" ]]; then
  compose stop event-info-service >/dev/null
  compose exec -T postgres psql -U postgres -d event_info -v ON_ERROR_STOP=1 -c "TRUNCATE TABLE pool_view, race_view;" >/dev/null
  compose exec -T kafka kafka-consumer-groups --bootstrap-server kafka:9092 \
    --group event-info-service --all-topics --reset-offsets --to-earliest --execute >/dev/null
  compose start event-info-service >/dev/null

  deadline=$((SECONDS + TIMEOUT_SECONDS))
  while (( SECONDS < deadline )); do
    after_counts="$(compose exec -T postgres psql -U postgres -d event_info -A -t -F $'\t' -c "$snapshot_sql" | tr -d '\r')"
    after_race="$(printf '%s\n' "$after_counts" | sed -n '1p')"
    after_pool="$(printf '%s\n' "$after_counts" | sed -n '2p')"
    if [[ "${after_race:-0}" -ge "${before_race:-0}" && "${after_pool:-0}" -ge "${before_pool:-0}" ]]; then
      break
    fi
    sleep 2
  done
else
  after_race="$before_race"
  after_pool="$before_pool"
fi

python3 - "$REPORT_PATH" "$EXECUTE" "$before_race" "$before_pool" "$after_race" "$after_pool" <<'PY'
import json, sys
report, execute, b_race, b_pool, a_race, a_pool = sys.argv[1:]
b_race_i = int(b_race or 0)
b_pool_i = int(b_pool or 0)
a_race_i = int(a_race or 0)
a_pool_i = int(a_pool or 0)
parity = (a_race_i >= b_race_i and a_pool_i >= b_pool_i) if execute == "1" else True
doc = {
    "check": "event-info-rebuild-proof",
    "executeMode": execute == "1",
    "before": {"raceViewCount": b_race_i, "poolViewCount": b_pool_i},
    "after": {"raceViewCount": a_race_i, "poolViewCount": a_pool_i},
    "parityPass": parity,
}
with open(report, "w", encoding="utf-8") as fh:
    json.dump(doc, fh, indent=2)
print(json.dumps(doc, indent=2))
print(f"[EVENTINFO-REBUILD] report={report}")
PY

if [[ "$EXECUTE" == "1" && "${after_race:-0}" -lt "${before_race:-0}" ]]; then
  echo "[FAIL] race_view rebuild parity failed" >&2
  exit 2
fi
if [[ "$EXECUTE" == "1" && "${after_pool:-0}" -lt "${before_pool:-0}" ]]; then
  echo "[FAIL] pool_view rebuild parity failed" >&2
  exit 2
fi

echo "[PASS] Event-info rebuild proof complete"

