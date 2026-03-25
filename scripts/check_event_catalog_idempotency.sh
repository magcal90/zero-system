#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

CATALOG="docs/contracts/events/event-catalog.yaml"

python3 - <<'PY' "$CATALOG"
import re
import sys
from pathlib import Path

path = Path(sys.argv[1])
text = path.read_text(encoding="utf-8")

blocks = re.split(r"\n\s*-\s+eventName:\s+", text)
if len(blocks) <= 1:
    print(f"[FAIL] no contracts found in {path}")
    raise SystemExit(1)

errors = []
count_active = 0
for raw in blocks[1:]:
    head = raw.splitlines()[0].strip()
    body = "\n".join(raw.splitlines()[1:])
    if re.search(r"^\s*status:\s*active\s*$", body, flags=re.MULTILINE):
        count_active += 1
        if not re.search(r"^\s*idempotency:\s*\n\s*key:\s*\S+", body, flags=re.MULTILINE):
            errors.append(f"{head}: missing idempotency.key")

if errors:
    print("[FAIL] event-catalog idempotency metadata check failed:")
    for e in errors:
        print(f"  - {e}")
    raise SystemExit(1)

print(f"[PASS] event-catalog idempotency metadata present for {count_active} active contracts.")
PY

