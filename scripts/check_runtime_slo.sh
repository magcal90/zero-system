#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

RUN_PIPELINE=1
INT001_MODE=0

SLO_INT001_TOTAL_MAX_SEC="${SLO_INT001_TOTAL_MAX_SEC:-600}"
SLO_INT001_POOL_REG_MAX_SEC="${SLO_INT001_POOL_REG_MAX_SEC:-90}"
SLO_INT001_SETTLEMENT_MAX_SEC="${SLO_INT001_SETTLEMENT_MAX_SEC:-120}"
SLO_INT001_CRITICAL_FLOW_MAX_SEC="${SLO_INT001_CRITICAL_FLOW_MAX_SEC:-180}"

usage() {
  cat <<'EOF'
Usage: ./scripts/check_runtime_slo.sh [--int001] [--skip-pipeline]

Checks runtime SLO baseline with deterministic pass/fail output:
  - connector lag + DLQ emptiness via check_event_pipeline
  - INT-001 latency evidence from /tmp/int001-latency.json

Threshold env vars:
  SLO_INT001_TOTAL_MAX_SEC
  SLO_INT001_POOL_REG_MAX_SEC
  SLO_INT001_SETTLEMENT_MAX_SEC
  SLO_INT001_CRITICAL_FLOW_MAX_SEC
EOF
}

while [[ $# -gt 0 ]]; do
  case "$1" in
    --int001)
      INT001_MODE=1
      shift
      ;;
    --skip-pipeline)
      RUN_PIPELINE=0
      shift
      ;;
    --help|-h)
      usage
      exit 0
      ;;
    *)
      printf 'Unknown argument: %s\n' "$1" >&2
      usage >&2
      exit 1
      ;;
  esac
done

if [[ "$INT001_MODE" != "1" ]]; then
  printf 'Only --int001 mode is currently supported for runtime SLO checks.\n' >&2
  exit 1
fi

if [[ "$RUN_PIPELINE" == "1" ]]; then
  printf '=== Runtime SLO: Pipeline Health ===\n'
  ./scripts/check_event_pipeline.sh --int001
fi

LATENCY_FILE="/tmp/int001-latency.json"
if [[ ! -s "$LATENCY_FILE" ]]; then
  printf '[FAIL] Missing INT-001 latency evidence: %s\n' "$LATENCY_FILE" >&2
  printf 'Run ./scripts/run_int001_happy_path.sh first.\n' >&2
  exit 1
fi

printf '\n=== Runtime SLO: INT-001 Latency ===\n'
python3 - <<'PY' \
  "$LATENCY_FILE" \
  "$SLO_INT001_TOTAL_MAX_SEC" \
  "$SLO_INT001_POOL_REG_MAX_SEC" \
  "$SLO_INT001_SETTLEMENT_MAX_SEC" \
  "$SLO_INT001_CRITICAL_FLOW_MAX_SEC"
import json
import sys
from pathlib import Path

latency_file = Path(sys.argv[1])
thresholds = {
    "totalRuntimeSeconds": int(sys.argv[2]),
    "poolRegistrationSeconds": int(sys.argv[3]),
    "settlementProjectionSeconds": int(sys.argv[4]),
    "criticalFlowSeconds": int(sys.argv[5]),
}

data = json.loads(latency_file.read_text(encoding="utf-8"))

checks = [
    ("totalRuntimeSeconds", "INT-001 total runtime"),
    ("poolRegistrationSeconds", "INT-001 pool registration"),
    ("settlementProjectionSeconds", "INT-001 settlement projection"),
    ("criticalFlowSeconds", "INT-001 critical flow"),
]

failed = False
summary = {
    "source": str(latency_file),
    "thresholds": thresholds,
    "results": [],
}

for key, label in checks:
    value = int(data.get(key, -1))
    limit = thresholds[key]
    passed = value >= 0 and value <= limit
    status = "PASS" if passed else "FAIL"
    print(f"[{status}] {label}: {value}s (max {limit}s)")
    summary["results"].append({
        "metric": key,
        "label": label,
        "valueSeconds": value,
        "maxSeconds": limit,
        "status": status,
    })
    if not passed:
        failed = True

summary["overall"] = "FAIL" if failed else "PASS"
Path("/tmp/runtime-slo-summary.json").write_text(json.dumps(summary, indent=2), encoding="utf-8")
print(f"SLO summary: /tmp/runtime-slo-summary.json")

if failed:
    raise SystemExit(1)
PY

printf '\n[PASS] Runtime SLO baseline checks passed.\n'
