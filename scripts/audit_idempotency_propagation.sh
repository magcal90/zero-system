#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

OUT="${OUT:-/tmp/idempotency-propagation-audit.json}"
CATALOG="docs/contracts/events/event-catalog.yaml"

python3 - <<'PY' "$CATALOG" "$OUT"
import json
import re
import sys
from pathlib import Path

catalog = Path(sys.argv[1]).read_text(encoding="utf-8")
entries = re.findall(r"idempotency:\s*\n\s*key:\s*(.+)", catalog)
overall = "PASS" if len(entries) > 0 else "WARN"
doc = {
    "catalog": sys.argv[1],
    "idempotencyKeyEntries": len(entries),
    "overall": overall,
    "note": "No explicit idempotency key metadata found in catalog; treat as follow-up hardening item." if overall == "WARN" else "",
}
Path(sys.argv[2]).write_text(json.dumps(doc, indent=2), encoding="utf-8")
print(f"[{doc['overall']}] idempotency propagation audit: {sys.argv[2]}")
PY
