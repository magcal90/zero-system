#!/usr/bin/env bash
set -euo pipefail

SUMMARY_PATH="${1:-/tmp/mvp2-readiness-summary.json}"

if [[ ! -f "$SUMMARY_PATH" ]]; then
  echo "[MVP2-READINESS-ARTIFACTS][FAIL] missing summary: $SUMMARY_PATH" >&2
  exit 1
fi

python3 - "$SUMMARY_PATH" <<'PY'
import json
import os
import sys
from pathlib import Path

path = Path(sys.argv[1])
obj = json.loads(path.read_text(encoding="utf-8"))
status = obj.get("status")
failed_phase = obj.get("failedPhase")
phases = obj.get("phases", [])
issues = []

phase_by_name = {}
for phase in phases:
    name = phase.get("name")
    if not name:
        continue
    phase_by_name[name] = phase

artifact_required_phases = {
    "Core Runtime Verification",
    "Identity Compatibility Window Check",
    "Event-Info Projection Freshness",
    "Event-Info Replay Rebuild Proof",
    "Settlement-Wallet Reconciliation (Strict)",
    "Roll-Bet Runtime Proof",
    "Roll-Bet Recovery Proof",
    "Duplicate Replay Proof",
    "OpenAPI Consumer Smoke Pack",
    "Online-Sale Trace Smoke",
    "LGTM Runtime Readiness",
    "OTLP Correlation Proof",
    "Demo Observability Stack (Bounded)",
    "Evidence Bundle",
}

for phase in phases:
    name = phase.get("name", "<unknown>")
    phase_status = str(phase.get("status", "")).upper()
    artifacts = phase.get("artifacts", [])
    for artifact in artifacts:
        artifact_path = artifact.get("path")
        expected_exists = artifact.get("exists")
        actual_exists = bool(artifact_path and os.path.exists(artifact_path))
        if expected_exists != actual_exists:
            issues.append(
                f"phase '{name}' artifact exists mismatch for {artifact_path}: summary={expected_exists} actual={actual_exists}"
            )
        if actual_exists and os.path.isfile(artifact_path) and os.path.getsize(artifact_path) == 0:
            issues.append(f"phase '{name}' artifact is empty: {artifact_path}")
        if phase_status == "PASS" and actual_exists and artifact_path and artifact_path.endswith(".json"):
            try:
                payload = json.loads(Path(artifact_path).read_text(encoding="utf-8"))
            except Exception:
                payload = None
            if isinstance(payload, dict):
                if payload.get("pass") is False:
                    issues.append(f"phase '{name}' is PASS but artifact reports pass=false: {artifact_path}")
                artifact_status = payload.get("status")
                if isinstance(artifact_status, str) and artifact_status.upper() in {"FAIL", "FAILED", "ERROR"}:
                    issues.append(
                        f"phase '{name}' is PASS but artifact reports status={artifact_status}: {artifact_path}"
                    )

if status == "FAIL":
    if not failed_phase:
        issues.append("status=FAIL but failedPhase is empty")
    elif failed_phase not in phase_by_name:
        issues.append(f"failedPhase '{failed_phase}' missing from phases list")
    else:
        failed = phase_by_name[failed_phase]
        artifacts = failed.get("artifacts", [])
        if failed_phase in artifact_required_phases:
            if not artifacts:
                issues.append(f"failedPhase '{failed_phase}' requires artifacts but none recorded")
            elif not any(a.get("exists") for a in artifacts):
                issues.append(f"failedPhase '{failed_phase}' requires at least one existing artifact")

if status == "PASS":
    evidence_phase = phase_by_name.get("Evidence Bundle")
    if not evidence_phase:
        issues.append("status=PASS but 'Evidence Bundle' phase missing")
    else:
        artifacts = evidence_phase.get("artifacts", [])
        if not artifacts:
            issues.append("'Evidence Bundle' phase has no artifacts")
        elif not any(a.get("exists") for a in artifacts):
            issues.append("'Evidence Bundle' phase has no existing artifacts")

if issues:
    for issue in issues:
        print(f"[MVP2-READINESS-ARTIFACTS][FAIL] {issue}")
    raise SystemExit(1)

print(f"[MVP2-READINESS-ARTIFACTS][PASS] {path}")
PY
