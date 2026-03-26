#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

REPORT_PATH="${REPORT_PATH:-/tmp/rollbet-chaos-matrix-v3.json}"

run_case() {
  local name="$1"
  local log_path="$2"
  shift 2
  if "$@" >"$log_path" 2>&1; then
    python3 - "$name" "PASS" "$log_path" <<'PY'
import json, sys
print(json.dumps({"scenario": sys.argv[1], "status": sys.argv[2], "log": sys.argv[3]}, separators=(",", ":")))
PY
    return 0
  fi
  python3 - "$name" "FAIL" "$log_path" <<'PY'
import json, sys
print(json.dumps({"scenario": sys.argv[1], "status": sys.argv[2], "log": sys.argv[3]}, separators=(",", ":")))
PY
  return 1
}

rows=""
overall="PASS"

append_row() {
  rows+=$'\n'"$1"
}

row="$(run_case "baseline-runtime-proof" "/tmp/rollbet-chaos-v3-runtime.log" ./scripts/run_rollbet_runtime_proof.sh)" || overall="FAIL"
append_row "$row"

row="$(run_case "recovery-proof" "/tmp/rollbet-chaos-v3-recovery.log" ./scripts/run_rollbet_recovery_proof.sh)" || overall="FAIL"
append_row "$row"

row="$(run_case "duplicate-burst-proof" "/tmp/rollbet-chaos-v3-duplicate.log" ./scripts/run_duplicate_replay_proof.sh)" || overall="FAIL"
append_row "$row"

row="$(run_case "out-of-order-proof" "/tmp/rollbet-chaos-v3-outoforder.log" ./scripts/run_out_of_order_leg_proof.sh)" || overall="FAIL"
append_row "$row"

row="$(run_case "runtime-chaos-pack" "/tmp/rollbet-chaos-v3-runtime-chaos.log" ./scripts/run_runtime_chaos_pack.sh --reuse-runtime)" || overall="FAIL"
append_row "$row"

generated_at="$(date -u +"%Y-%m-%dT%H:%M:%SZ")"
python3 - "$REPORT_PATH" "$generated_at" "$overall" "$rows" <<'PY'
import json
import sys

report_path, generated_at, overall, rows = sys.argv[1:]
cases = []
for line in rows.splitlines():
    line = line.strip()
    if not line:
        continue
    cases.append(json.loads(line))

doc = {
    "check": "rollbet-chaos-matrix-v3",
    "generatedAt": generated_at,
    "overallStatus": overall,
    "scenarios": cases,
}
with open(report_path, "w", encoding="utf-8") as fh:
    json.dump(doc, fh, indent=2)
print(json.dumps(doc, indent=2))
print(f"[ROLLBET-CHAOS-V3] report={report_path}")
PY

if [[ "$overall" != "PASS" ]]; then
  exit 2
fi
