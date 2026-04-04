#!/usr/bin/env bash
set -euo pipefail

SUMMARY_PATH="${1:-/tmp/mvp2-readiness-summary.json}"

if [[ ! -f "$SUMMARY_PATH" ]]; then
  echo "[MVP2-READINESS-SUMMARY] missing file: $SUMMARY_PATH" >&2
  exit 1
fi

python3 - "$SUMMARY_PATH" <<'PY'
import json
import sys
from pathlib import Path

path = Path(sys.argv[1])
data = json.loads(path.read_text(encoding="utf-8"))

status = data.get("status", "UNKNOWN")
failed = data.get("failedPhase")
total = data.get("totalDurationSeconds", 0)
print(f"[MVP2-READINESS-SUMMARY] status={status} durationSeconds={total} file={path}")

phases = data.get("phases", [])
if failed:
    print(f"[MVP2-READINESS-SUMMARY] failedPhase={failed}")
    for phase in phases:
        if phase.get("name") != failed:
            continue
        artifacts = phase.get("artifacts", [])
        if not artifacts:
            print("[MVP2-READINESS-SUMMARY] failedPhaseArtifacts=none")
            break
        for artifact in artifacts:
            p = artifact.get("path")
            exists = artifact.get("exists")
            print(f"[MVP2-READINESS-SUMMARY] artifact exists={exists} path={p}")
        break
else:
    print(f"[MVP2-READINESS-SUMMARY] phases={len(phases)}")
PY
