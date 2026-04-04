#!/usr/bin/env bash
set -euo pipefail

SUMMARY_PATH="${1:-/tmp/mvp2-readiness-summary.json}"

if [[ ! -f "$SUMMARY_PATH" ]]; then
  echo "[MVP2-READINESS-SCHEMA][FAIL] missing summary: $SUMMARY_PATH" >&2
  exit 1
fi

python3 - "$SUMMARY_PATH" <<'PY'
import json
import sys
from pathlib import Path

path = Path(sys.argv[1])
obj = json.loads(path.read_text(encoding="utf-8"))

required_root = {
    "generatedAt": str,
    "runId": str,
    "mode": str,
    "status": str,
    "totalDurationSeconds": int,
    "phaseCount": int,
    "phases": list,
}

for key, typ in required_root.items():
    if key not in obj:
        raise SystemExit(f"[MVP2-READINESS-SCHEMA][FAIL] missing root key: {key}")
    if not isinstance(obj[key], typ):
        raise SystemExit(f"[MVP2-READINESS-SCHEMA][FAIL] invalid type for {key}: expected {typ.__name__}")

if obj["status"] not in {"PASS", "FAIL"}:
    raise SystemExit(f"[MVP2-READINESS-SCHEMA][FAIL] invalid status: {obj['status']}")

phases = obj["phases"]
if len(phases) != obj["phaseCount"]:
    raise SystemExit(
        f"[MVP2-READINESS-SCHEMA][FAIL] phaseCount mismatch: phaseCount={obj['phaseCount']} actual={len(phases)}"
    )

for index, phase in enumerate(phases):
    if not isinstance(phase, dict):
        raise SystemExit(f"[MVP2-READINESS-SCHEMA][FAIL] phase[{index}] is not object")
    for req in ("name", "status", "durationSeconds", "artifacts"):
        if req not in phase:
            raise SystemExit(f"[MVP2-READINESS-SCHEMA][FAIL] phase[{index}] missing key: {req}")
    if phase["status"] not in {"PASS", "FAIL"}:
        raise SystemExit(f"[MVP2-READINESS-SCHEMA][FAIL] phase[{index}] invalid status: {phase['status']}")
    if not isinstance(phase["durationSeconds"], int):
        raise SystemExit(f"[MVP2-READINESS-SCHEMA][FAIL] phase[{index}] durationSeconds not int")
    artifacts = phase["artifacts"]
    if not isinstance(artifacts, list):
        raise SystemExit(f"[MVP2-READINESS-SCHEMA][FAIL] phase[{index}] artifacts not list")
    for aidx, artifact in enumerate(artifacts):
        if not isinstance(artifact, dict):
            raise SystemExit(f"[MVP2-READINESS-SCHEMA][FAIL] phase[{index}] artifact[{aidx}] not object")
        if "path" not in artifact or "exists" not in artifact:
            raise SystemExit(f"[MVP2-READINESS-SCHEMA][FAIL] phase[{index}] artifact[{aidx}] missing path/exists")
        if not isinstance(artifact["path"], str):
            raise SystemExit(f"[MVP2-READINESS-SCHEMA][FAIL] phase[{index}] artifact[{aidx}] path not string")
        if not isinstance(artifact["exists"], bool):
            raise SystemExit(f"[MVP2-READINESS-SCHEMA][FAIL] phase[{index}] artifact[{aidx}] exists not bool")

print(f"[MVP2-READINESS-SCHEMA][PASS] {path}")
PY
