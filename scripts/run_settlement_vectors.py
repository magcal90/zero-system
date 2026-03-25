#!/usr/bin/env python3
from __future__ import annotations

import json
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
VEC = ROOT / "docs" / "tests" / "settlement-vectors.json"
OUT = Path("/tmp/settlement-vectors-result.json")

data = json.loads(VEC.read_text(encoding="utf-8"))
results = []
failed = False
for v in data["vectors"]:
    net = int(v["netPool"])
    units = int(v["winningUnits"])
    declared = net // units
    breakage = net - declared * units
    ok = declared == int(v["expectedDeclaredDividend"]) and breakage == int(v["expectedBreakage"])
    results.append({
        "betType": v["betType"],
        "declared": declared,
        "breakage": breakage,
        "expectedDeclared": v["expectedDeclaredDividend"],
        "expectedBreakage": v["expectedBreakage"],
        "status": "PASS" if ok else "FAIL",
    })
    if not ok:
        failed = True

OUT.write_text(json.dumps({"results": results, "overall": "FAIL" if failed else "PASS"}, indent=2), encoding="utf-8")
print(f"[{'FAIL' if failed else 'PASS'}] settlement vectors: {OUT}")
raise SystemExit(1 if failed else 0)
