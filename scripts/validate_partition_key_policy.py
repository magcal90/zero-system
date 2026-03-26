#!/usr/bin/env python3
from __future__ import annotations

from pathlib import Path
import re

ROOT = Path(__file__).resolve().parent.parent
catalog_text = (ROOT / "docs/contracts/events/event-catalog.yaml").read_text(encoding="utf-8")
policy_text = (ROOT / "docs/contracts/events/partition-key-policy.yaml").read_text(encoding="utf-8")

allowed = set(re.findall(r"^\s*-\s+producer:\s*([a-z0-9-]+)\s*$", policy_text, flags=re.MULTILINE))
errors = []
blocks = re.split(r"\n\s*-\s+eventName:\s+", catalog_text)
for raw in blocks[1:]:
    name = raw.splitlines()[0].strip()
    body = "\n".join(raw.splitlines()[1:])
    if not re.search(r"^\s*status:\s*active\s*$", body, flags=re.MULTILINE):
        continue
    m = re.search(r"^\s*producer:\s*([a-z0-9-]+)\s*$", body, flags=re.MULTILINE)
    producer = m.group(1) if m else ""
    if producer not in allowed:
        errors.append(f"{name}: producer '{producer}' missing in partition-key-policy")

if errors:
    print("[FAIL] partition key policy validation failed:")
    for e in errors:
        print(f"  - {e}")
    raise SystemExit(1)

print(f"[PASS] partition key policy validated for active producers ({len(allowed)}).")
