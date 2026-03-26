#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

SUMMARY_JSON="${SUMMARY_JSON:-/tmp/mvp2-final-signoff-summary.json}"
CHECKLIST_DOC="docs/deployment/MVP2.1-CUTOVER-CHECKLIST-109.md"

run_step() {
  local name="$1"
  shift
  printf '\n=== %s ===\n' "$name"
  "$@"
}

run_step "Strict Readiness Gate" ./scripts/run_mvp2_readiness_gate.sh --strict
run_step "Refresh INT-001 Runtime" ./scripts/run_int001_happy_path.sh
run_step "Event-Info Rebuild Proof" ./scripts/run_event_info_rebuild_proof.sh --report /tmp/event-info-replay-rebuild-proof.json
run_step "Settlement-Wallet Reconciliation (Strict)" ./scripts/reconcile_settlement_wallet.sh --older-than-minutes 240 --limit 200 --strict
run_step "Bounded Runtime Chaos Pack" ./scripts/run_runtime_chaos_pack.sh --reuse-runtime
run_step "Observability Snapshot Pack" ./scripts/run_demo_observability_stack.sh --int001 --out-dir /tmp/mvp-observability

bundle_output="$(./scripts/build_mvp2_evidence_bundle.sh)"
printf '%s\n' "$bundle_output"
bundle_path="$(printf '%s\n' "$bundle_output" | sed -n 's/^\[EVIDENCE\] bundle=//p' | tail -n 1)"

generated_at="$(date -u +"%Y-%m-%dT%H:%M:%SZ")"
python3 - "$generated_at" "$bundle_path" "$CHECKLIST_DOC" > "$SUMMARY_JSON" <<'PY'
import json
import os
import sys

generated_at, bundle_path, checklist = sys.argv[1:]
doc = {
    "generatedAt": generated_at,
    "overallStatus": "PASS",
    "steps": [
        {"name": "Strict Readiness Gate", "status": "PASS"},
        {"name": "Refresh INT-001 Runtime", "status": "PASS"},
        {"name": "Event-Info Rebuild Proof", "status": "PASS"},
        {"name": "Settlement-Wallet Reconciliation (Strict)", "status": "PASS"},
        {"name": "Bounded Runtime Chaos Pack", "status": "PASS"},
        {"name": "Observability Snapshot Pack", "status": "PASS"},
        {"name": "Evidence Bundle", "status": "PASS", "bundlePath": bundle_path},
    ],
    "artifacts": {
        "summary": "/tmp/mvp2-final-signoff-summary.json",
        "checklistDoc": checklist,
        "evidenceBundle": bundle_path,
    },
}
print(json.dumps(doc, indent=2))
PY

cat "$SUMMARY_JSON"
printf '\n[MVP2-SIGNOFF] summary=%s\n' "$SUMMARY_JSON"
printf '[MVP2-SIGNOFF] checklist=%s\n' "$CHECKLIST_DOC"
