#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

MODE="warn"
OUTPUT_JSON="${EVENT_INFO_REBUILD_PROOF_OUTPUT:-/tmp/event-info-rebuild-proof.json}"
BEFORE_JSON="/tmp/event-info-projection-before.json"
AFTER_JSON="/tmp/event-info-projection-after.json"
REBUILD_CMD=""

usage() {
  cat <<'EOF'
Usage: ./scripts/run_event_info_replay_rebuild_proof.sh [--warn-only|--strict] [--rebuild-cmd "cmd"] [--output PATH]

Captures before/after event-info projection snapshots and reports parity.
If --rebuild-cmd is supplied, it is executed between snapshots (operator-managed replay step).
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
    --rebuild-cmd)
      REBUILD_CMD="$2"
      shift 2
      ;;
    --output)
      OUTPUT_JSON="$2"
      shift 2
      ;;
    --report)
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

snapshot_projection() {
  local target="$1"
  local sql="
SELECT jsonb_build_object(
  'raceCount', (SELECT COUNT(*) FROM \"RACE_VIEW\"),
  'poolCount', (SELECT COUNT(*) FROM \"POOL_VIEW\"),
  'races', COALESCE((
      SELECT jsonb_agg(jsonb_build_object(
          'raceId', rv.\"RACE_ID\"::text,
          'meetingId', rv.\"MEETING_ID\"::text,
          'phase', rv.\"PHASE\",
          'updatedAt', to_char(rv.\"UPDATED_AT\" AT TIME ZONE 'UTC', 'YYYY-MM-DD\"T\"HH24:MI:SS\"Z\"'),
          'totalStakeCents', rv.\"TOTAL_STAKE_CENTS\",
          'totalPayoutCents', rv.\"TOTAL_PAYOUT_CENTS\",
          'totalWalletCreditsCents', rv.\"TOTAL_WALLET_CREDITS_CENTS\"
      ) ORDER BY rv.\"RACE_ID\")
      FROM \"RACE_VIEW\" rv
  ), '[]'::jsonb)
);"
  compose exec -T postgres psql -U postgres -d event_info -A -t -v ON_ERROR_STOP=1 -c "$sql" > "$target"
}

if ! compose ps --services --filter status=running | grep -Fxq postgres; then
  if [[ "$MODE" == "strict" ]]; then
    echo "[FAIL] postgres is not running; cannot execute event-info rebuild proof"
    exit 1
  fi
  echo "[WARN] postgres is not running; skipping event-info rebuild proof"
  exit 0
fi

if ! snapshot_projection "$BEFORE_JSON" 2>/tmp/event-info-rebuild-before.err; then
  if [[ "$MODE" == "strict" ]]; then
    echo "[FAIL] failed to capture pre-rebuild snapshot (see /tmp/event-info-rebuild-before.err)"
    exit 1
  fi
  echo "[WARN] failed to capture pre-rebuild snapshot (see /tmp/event-info-rebuild-before.err)"
  exit 0
fi

if [[ -n "$REBUILD_CMD" ]]; then
  echo "[INFO] executing rebuild command: $REBUILD_CMD"
  bash -lc "$REBUILD_CMD"
else
  echo "[INFO] no rebuild command supplied; parity comparison uses current projection state"
fi

if ! snapshot_projection "$AFTER_JSON" 2>/tmp/event-info-rebuild-after.err; then
  if [[ "$MODE" == "strict" ]]; then
    echo "[FAIL] failed to capture post-rebuild snapshot (see /tmp/event-info-rebuild-after.err)"
    exit 1
  fi
  echo "[WARN] failed to capture post-rebuild snapshot (see /tmp/event-info-rebuild-after.err)"
  exit 0
fi

python3 - "$BEFORE_JSON" "$AFTER_JSON" "$OUTPUT_JSON" "$MODE" <<'PY'
import json
import sys
from datetime import datetime, timezone

before_path, after_path, output_path, mode = sys.argv[1:]
before = json.load(open(before_path, "r", encoding="utf-8"))
after = json.load(open(after_path, "r", encoding="utf-8"))

def norm(doc):
    races = doc.get("races") or []
    keyed = {r["raceId"]: r for r in races if "raceId" in r}
    return {
        "raceCount": int(doc.get("raceCount", 0)),
        "poolCount": int(doc.get("poolCount", 0)),
        "races": keyed,
    }

b = norm(before)
a = norm(after)
changed = []
for race_id in sorted(set(b["races"]) | set(a["races"])):
    if b["races"].get(race_id) != a["races"].get(race_id):
        changed.append(race_id)

status = "PASS" if not changed and b["raceCount"] == a["raceCount"] and b["poolCount"] == a["poolCount"] else "WARN"
summary = {
    "generatedAt": datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"),
    "mode": mode,
    "status": status,
    "before": {"raceCount": b["raceCount"], "poolCount": b["poolCount"]},
    "after": {"raceCount": a["raceCount"], "poolCount": a["poolCount"]},
    "changedRaceIds": changed,
    "beforeSnapshot": before_path,
    "afterSnapshot": after_path,
}
with open(output_path, "w", encoding="utf-8") as fh:
    json.dump(summary, fh, indent=2)
print(json.dumps(summary))
PY

echo "[INFO] event-info rebuild proof summary: $OUTPUT_JSON"

result_status="$(python3 - "$OUTPUT_JSON" <<'PY'
import json,sys
print(json.load(open(sys.argv[1], "r", encoding="utf-8")).get("status","WARN"))
PY
)"

if [[ "$result_status" == "PASS" ]]; then
  echo "[PASS] event-info replay/rebuild parity matched"
  exit 0
fi

if [[ "$MODE" == "strict" ]]; then
  echo "[FAIL] event-info replay/rebuild parity mismatch (see $OUTPUT_JSON)"
  exit 1
fi

echo "[WARN] event-info replay/rebuild parity mismatch (see $OUTPUT_JSON)"
