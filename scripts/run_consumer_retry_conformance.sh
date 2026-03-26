#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

OUT="${OUT:-/tmp/consumer-retry-conformance.json}"

./scripts/check_consumer_retry_consistency.sh >/tmp/consumer-retry-consistency.log 2>&1
./scripts/run_dlq_replay_certification.sh >/tmp/consumer-retry-dlq-cert.log 2>&1

python3 - <<'PY' "$OUT"
import json
import sys
from pathlib import Path

doc = {
    "retryConsistencyLog": "/tmp/consumer-retry-consistency.log",
    "dlqCertificationLog": "/tmp/consumer-retry-dlq-cert.log",
    "overall": "PASS",
}
Path(sys.argv[1]).write_text(json.dumps(doc, indent=2), encoding="utf-8")
print(f"[PASS] consumer retry conformance: {sys.argv[1]}")
PY

