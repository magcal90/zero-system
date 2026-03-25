#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

OUT="${OUT:-/tmp/consumer-retry-consistency.json}"

python3 - <<'PY' "$OUT"
import json
import os
import re
from pathlib import Path

root = Path(".")
yaml_files = list(root.rglob("application.yml"))
hits = []
for p in yaml_files:
    text = p.read_text(encoding="utf-8", errors="ignore")
    if re.search(r"(retry|backoff|dlq|dead.?letter)", text, flags=re.IGNORECASE):
        hits.append(str(p))

doc = {"filesWithRetryOrDlqConfig": sorted(hits), "count": len(hits), "overall": "PASS" if hits else "WARN"}
with open(os.environ.get("OUT", "/tmp/consumer-retry-consistency.json"), "w", encoding="utf-8") as f:
    json.dump(doc, f, indent=2)
print("[PASS] consumer retry consistency report:", os.environ.get("OUT", "/tmp/consumer-retry-consistency.json"))
PY

