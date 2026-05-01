#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

REPORT_PATH="${REPORT_PATH:-/tmp/bettype-semantics-smoke.json}"
M2_LOCAL="${M2_LOCAL:-/tmp/zero-system-m2}"

usage() {
  cat <<'EOF'
Usage: ./scripts/check_bettype_semantics_smoke.sh [--report PATH]

Runs canonical bet-type semantic smoke coverage to ensure:
- WIN/PLACE style split-by-selection behavior
- FORECAST unordered combination behavior
- TIERCE/QUARTET ordered exact sequence behavior
EOF
}

while [[ $# -gt 0 ]]; do
  case "$1" in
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

set +e
mvn -q -Dmaven.repo.local="${M2_LOCAL}" \
  -pl tests/unit-tests -am \
  -Dtest=CanonicalSelectionScenarioTest \
  -DfailIfNoTests=false \
  -Dsurefire.failIfNoSpecifiedTests=false test
rc=$?
set -e

python3 - "$REPORT_PATH" "$rc" <<'PY'
import json
import sys
from datetime import datetime, timezone

report_path = sys.argv[1]
rc = int(sys.argv[2])
passed = rc == 0
doc = {
    "check": "bettype-semantics-smoke",
    "generatedAt": datetime.now(timezone.utc).isoformat().replace("+00:00", "Z"),
    "pass": passed,
    "status": "PASS" if passed else "FAIL",
    "suite": "CanonicalSelectionScenarioTest",
    "covers": [
        "WIN/PLACE multi-selection split semantics",
        "FORECAST unordered combinations",
        "PLACE_FORECAST (PFT) unordered combinations",
        "TRIO (TRO/TRIO) unordered combinations",
        "TIERCE ordered exact combinations",
        "QUARTET ordered exact combinations",
        "canonical key/mask propagation across pool/dividend/settlement/event-info",
    ],
}
with open(report_path, "w", encoding="utf-8") as fh:
    json.dump(doc, fh, indent=2)
print(json.dumps(doc, indent=2))
print(f"[BETTYPE-SEMANTICS] report={report_path}")
PY

if (( rc != 0 )); then
  echo "[BETTYPE-SEMANTICS][FAIL] canonical bet-type semantic smoke failed" >&2
  exit "$rc"
fi

echo "[BETTYPE-SEMANTICS][PASS] canonical bet-type semantic smoke passed"
