#!/usr/bin/env bash
set -euo pipefail

RACE_EVIDENCE_FILE="${RACE_EVIDENCE_FILE:-/tmp/int001-latency.json}"
OUT_FILE="${RACE_PORTAL_RUNTIME_SMOKE_OUT:-/tmp/race-portal-runtime-smoke.json}"
ORCHESTRATOR_BASE_URL="${RACE_PORTAL_ORCHESTRATOR_BASE_URL:-http://localhost:8087}"

if [[ ! -f "$RACE_EVIDENCE_FILE" ]]; then
  echo "[race-portal-runtime][FAIL] missing race evidence: $RACE_EVIDENCE_FILE" >&2
  exit 1
fi

RACE_ID="$(python3 - "$RACE_EVIDENCE_FILE" <<'PY'
import json
import sys
from pathlib import Path

payload = json.loads(Path(sys.argv[1]).read_text(encoding="utf-8"))
race_id = payload.get("raceId")
if not race_id:
    raise SystemExit(1)
print(race_id)
PY
)"

auth_args=()
if [[ -n "${STATUS_PORTAL_AUTH_USERNAME:-}" && -n "${STATUS_PORTAL_AUTH_PASSWORD:-}" ]]; then
  auth_args=(-u "${STATUS_PORTAL_AUTH_USERNAME}:${STATUS_PORTAL_AUTH_PASSWORD}")
fi

url="${ORCHESTRATOR_BASE_URL}/internal/race-portal/${RACE_ID}"
response_file="/tmp/race-portal-runtime-response.json"
status_code="$(curl -sS "${auth_args[@]}" -o "$response_file" -w '%{http_code}' "$url" || echo "000")"
if [[ "$status_code" != "200" ]]; then
  echo "[race-portal-runtime][FAIL] request failed status=$status_code url=$url" >&2
  exit 1
fi

python3 - "$response_file" "$RACE_ID" "$OUT_FILE" <<'PY'
import json
import sys
from pathlib import Path

payload = json.loads(Path(sys.argv[1]).read_text(encoding="utf-8"))
race_id = sys.argv[2]
out_path = Path(sys.argv[3])

if payload.get("raceId") != race_id:
    raise SystemExit("race portal payload raceId mismatch")

source = payload.get("sourceStatus") or {}
required = ["eventInfo", "pool", "dividend"]
missing = [name for name in required if name not in source]
if missing:
    raise SystemExit(f"missing sourceStatus entries: {missing}")

result = {
    "raceId": race_id,
    "sourceStatus": {name: source.get(name) for name in required},
    "officialDividends": payload.get("officialDividends"),
    "approximateDividends": payload.get("approximateDividends"),
}
out_path.write_text(json.dumps(result, indent=2), encoding="utf-8")
print(f"[race-portal-runtime][PASS] output={out_path}")
PY
