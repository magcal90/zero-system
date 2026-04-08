#!/usr/bin/env bash
set -euo pipefail

SUMMARY_PATH="${1:-/tmp/mvp2-readiness-summary.json}"

if [[ ! -f "$SUMMARY_PATH" ]]; then
  echo "[MVP2-STRICT-SKIP][PASS] summary missing at $SUMMARY_PATH (nothing to enforce)"
  exit 0
fi

python3 - "$SUMMARY_PATH" <<'PY'
import json
import os
import sys
from pathlib import Path

summary_path = Path(sys.argv[1])
data = json.loads(summary_path.read_text(encoding="utf-8"))
mode = str(data.get("mode") or "").strip().lower()
if mode != "strict":
    print("[MVP2-STRICT-SKIP][PASS] non-strict summary")
    raise SystemExit(0)

allowlist = set()
for item in data.get("strictSkipAllowlist") or []:
    if isinstance(item, str) and item.strip():
        allowlist.add(item.strip())
env_allowlist = os.environ.get("MVP2_STRICT_SKIP_ALLOWLIST", "")
for item in env_allowlist.split(","):
    item = item.strip()
    if item:
        allowlist.add(item)

violations = list(data.get("strictSkipViolations") or [])
if not violations:
    # Fallback scan for older summaries that may not include strictSkipViolations.
    for phase in data.get("phases") or []:
        phase_name = phase.get("name")
        if not phase_name or phase_name in allowlist:
            continue
        for artifact in phase.get("artifacts") or []:
            if str(artifact.get("status") or "").upper() == "SKIPPED":
                violations.append(
                    {
                        "phase": phase_name,
                        "artifacts": [
                            {
                                "path": artifact.get("path"),
                                "reason": artifact.get("reason"),
                            }
                        ],
                    }
                )
                break

if violations:
    print("[MVP2-STRICT-SKIP][FAIL] strict skip violations detected")
    for violation in violations:
        print(f"  - phase={violation.get('phase')}")
    raise SystemExit(1)

print("[MVP2-STRICT-SKIP][PASS] no strict skip violations")
PY
