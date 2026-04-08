#!/usr/bin/env bash
set -euo pipefail

RACE_EVIDENCE_FILE="${RACE_EVIDENCE_FILE:-/tmp/int001-latency.json}"
RACE_DETAIL_FILE="${RACE_DETAIL_FILE:-/tmp/int001-race.json}"
OUT_FILE="${RACE_PORTAL_RUNTIME_SMOKE_OUT:-/tmp/race-portal-runtime-smoke.json}"
ORCHESTRATOR_BASE_URL="${RACE_PORTAL_ORCHESTRATOR_BASE_URL:-http://localhost:8087}"
REQUIRE_ORCHESTRATOR="${RACE_PORTAL_RUNTIME_REQUIRE_ORCHESTRATOR:-false}"
HEALTH_RETRIES="${RACE_PORTAL_HEALTH_RETRIES:-20}"
HEALTH_RETRY_SLEEP_SEC="${RACE_PORTAL_HEALTH_RETRY_SLEEP_SEC:-3}"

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

MEETING_ID=""
RACE_NUMBER=""
if [[ -f "$RACE_DETAIL_FILE" ]]; then
  readarray -t meeting_and_number < <(python3 - "$RACE_DETAIL_FILE" <<'PY'
import json
import sys
from pathlib import Path

payload = json.loads(Path(sys.argv[1]).read_text(encoding="utf-8"))
meeting_id = payload.get("meetingId") or ""
race_number = payload.get("raceNumber")
print(meeting_id)
print("" if race_number is None else str(race_number))
PY
)
  MEETING_ID="${meeting_and_number[0]:-}"
  RACE_NUMBER="${meeting_and_number[1]:-}"
fi

auth_args=()
if [[ -n "${STATUS_PORTAL_AUTH_USERNAME:-}" && -n "${STATUS_PORTAL_AUTH_PASSWORD:-}" ]]; then
  auth_args=(-u "${STATUS_PORTAL_AUTH_USERNAME}:${STATUS_PORTAL_AUTH_PASSWORD}")
fi

health_url="${ORCHESTRATOR_BASE_URL}/actuator/health"
health_status="000"
for (( attempt=1; attempt<=HEALTH_RETRIES; attempt++ )); do
  health_status="$(curl -sS "${auth_args[@]}" -o /tmp/race-portal-runtime-health.json -w '%{http_code}' "$health_url" || true)"
  if [[ "$health_status" == "200" ]]; then
    break
  fi
  if [[ "$attempt" -lt "$HEALTH_RETRIES" ]]; then
    sleep "$HEALTH_RETRY_SLEEP_SEC"
  fi
done
if [[ "$health_status" != "200" ]]; then
  if [[ "$REQUIRE_ORCHESTRATOR" == "true" ]]; then
    total_wait=$((HEALTH_RETRIES * HEALTH_RETRY_SLEEP_SEC))
    echo "[race-portal-runtime][FAIL] orchestrator health unavailable after ${total_wait}s status=$health_status url=$health_url" >&2
    exit 1
  fi
  python3 - "$OUT_FILE" "$ORCHESTRATOR_BASE_URL" "$health_status" <<'PY'
import json
import sys
from pathlib import Path

out_path = Path(sys.argv[1])
base_url = sys.argv[2]
status = sys.argv[3]
out_path.write_text(json.dumps({
    "status": "SKIPPED",
    "reason": "orchestrator-unreachable",
    "orchestratorBaseUrl": base_url,
    "healthStatus": status
}, indent=2), encoding="utf-8")
print(f"[race-portal-runtime][SKIP] orchestrator not reachable; output={out_path}")
PY
  exit 0
fi

url="${ORCHESTRATOR_BASE_URL}/internal/race-portal/${RACE_ID}"
response_file="/tmp/race-portal-runtime-response.json"
status_code="$(curl -sS "${auth_args[@]}" -o "$response_file" -w '%{http_code}' "$url" || true)"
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

if [[ -n "$MEETING_ID" && -n "$RACE_NUMBER" ]]; then
  encoded_meeting_id="$(python3 - "$MEETING_ID" <<'PY'
import sys, urllib.parse
print(urllib.parse.quote(sys.argv[1], safe=""))
PY
)"
  lookup_url="${ORCHESTRATOR_BASE_URL}/internal/race-portal/lookup?meetingId=${encoded_meeting_id}&raceNumber=${RACE_NUMBER}"
  lookup_status="$(curl -sS "${auth_args[@]}" -o /tmp/race-portal-runtime-lookup.json -w '%{http_code}' "$lookup_url" || true)"
  if [[ "$lookup_status" != "200" ]]; then
    echo "[race-portal-runtime][FAIL] lookup failed status=$lookup_status url=$lookup_url" >&2
    exit 1
  fi

  compare_url="${ORCHESTRATOR_BASE_URL}/internal/race-portal/compare?meetingId=${encoded_meeting_id}&limit=3&offset=0&sort=raceNumber_desc"
  compare_status="$(curl -sS "${auth_args[@]}" -o /tmp/race-portal-runtime-compare.json -w '%{http_code}' "$compare_url" || true)"
  if [[ "$compare_status" != "200" ]]; then
    echo "[race-portal-runtime][FAIL] compare failed status=$compare_status url=$compare_url" >&2
    exit 1
  fi

  invalid_compare_url="${ORCHESTRATOR_BASE_URL}/internal/race-portal/compare?meetingId=${encoded_meeting_id}&limit=3&offset=0&sort=bad"
  invalid_compare_status="$(curl -sS "${auth_args[@]}" -o /tmp/race-portal-runtime-compare-invalid.json -w '%{http_code}' "$invalid_compare_url" || true)"
  if [[ "$invalid_compare_status" != "400" ]]; then
    echo "[race-portal-runtime][FAIL] invalid compare request did not return 400 status=$invalid_compare_status url=$invalid_compare_url" >&2
    exit 1
  fi

  python3 - <<'PY'
import json
from pathlib import Path

lookup = json.loads(Path("/tmp/race-portal-runtime-lookup.json").read_text(encoding="utf-8"))
compare = json.loads(Path("/tmp/race-portal-runtime-compare.json").read_text(encoding="utf-8"))
if not lookup.get("raceId"):
    raise SystemExit("lookup payload missing raceId")
rows = compare.get("rows")
if not isinstance(rows, list):
    raise SystemExit("compare payload missing rows list")
total = compare.get("totalRaces")
if not isinstance(total, int):
    raise SystemExit("compare payload missing totalRaces")
if total < len(rows):
    raise SystemExit("compare payload has totalRaces smaller than returned rows")
print(f"[race-portal-runtime][PASS] lookup+compare validated rows={len(rows)}")
PY
fi
