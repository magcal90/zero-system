#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

STAMP="$(date -u +%Y%m%dT%H%M%SZ)"
OUT_DIR="/tmp/mvp2-evidence-${STAMP}"
OBS_DIR="${OBSERVABILITY_OUTPUT_DIR:-/tmp/mvp-observability}"
SINCE_EPOCH="${EVIDENCE_SINCE_EPOCH:-0}"
mkdir -p "${OUT_DIR}"

copy_if_exists() {
  local path="$1"
  local mtime
  if [[ -f "$path" ]]; then
    mtime="$(stat -c %Y "$path" 2>/dev/null || echo 0)"
    if (( mtime >= SINCE_EPOCH )); then
      cp "$path" "${OUT_DIR}/"
    fi
  fi
}

copy_if_exists /tmp/int001-wallet.json
copy_if_exists /tmp/int001-settlement.json
copy_if_exists /tmp/int001-latency.json
copy_if_exists /tmp/runtime-slo-summary.json
copy_if_exists /tmp/id-compat-window-report.json
copy_if_exists /tmp/event-info-freshness.json
copy_if_exists /tmp/event-info-rebuild-proof.json
copy_if_exists /tmp/rollbet-chaos-matrix-v3.json
copy_if_exists /tmp/openapi-smoke-summary.json
copy_if_exists /tmp/online-sale-trace-smoke.json
copy_if_exists /tmp/lgtm-runtime-readiness.json
copy_if_exists /tmp/lgtm-runtime-readiness.log
copy_if_exists /tmp/otlp-correlation-proof.json
copy_if_exists /tmp/openapi-consumer-smoke-pack.json
copy_if_exists /tmp/rollbet-workflow.json
copy_if_exists /tmp/rollbet-orchestrator-events.log
copy_if_exists /tmp/rollbet-pool-commands.log
copy_if_exists /tmp/rollbet-wagering-events.log
copy_if_exists /tmp/rollbet-recovery-summary.json
copy_if_exists /tmp/rollbet-recovery-workflow.json
copy_if_exists /tmp/rollbet-recovery-orchestrator-events.log
copy_if_exists /tmp/runtime-chaos-pack-summary.json
copy_if_exists /tmp/runtime-chaos-pack-int001.log
copy_if_exists /tmp/runtime-chaos-pack-rollbet-recovery.log
copy_if_exists /tmp/settlement-wallet-reconciliation.json
copy_if_exists "${OBS_DIR}/presentation-view.log"
copy_if_exists "${OBS_DIR}/event-pipeline.log"
copy_if_exists "${OBS_DIR}/db-debugger.log"
copy_if_exists "${OBS_DIR}/bet-timeline.log"
copy_if_exists "${OBS_DIR}/metrics-smoke.log"
copy_if_exists "${OBS_DIR}/metrics-smoke.json"
copy_if_exists /tmp/dlq-cert-summary.json
copy_if_exists /tmp/dup-proof.log
copy_if_exists /tmp/order-proof.log

if [[ -f "${ROOT_DIR}/scripts/generate_finance_truth_report.py" ]]; then
  python3 "${ROOT_DIR}/scripts/generate_finance_truth_report.py" \
    --wallet /tmp/int001-wallet.json \
    --settlement /tmp/int001-settlement.json \
    --summary /tmp/mvp2-readiness-summary.json \
    --out /tmp/finance-truth-report.json || true
fi
copy_if_exists /tmp/finance-truth-report.json

tar -czf "${OUT_DIR}.tar.gz" -C /tmp "$(basename "${OUT_DIR}")"

python3 - <<'PY' "${OUT_DIR}.tar.gz" /tmp/online-sale-trace-smoke.json /tmp/otlp-correlation-proof.json /tmp/mvp2-evidence-latest.json
import json
import os
import sys
from datetime import datetime, timezone

bundle_path, online_sale_path, otlp_path, output_path = sys.argv[1:5]
doc = {
    "generatedAt": datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"),
    "bundlePath": bundle_path,
    "exists": os.path.exists(bundle_path),
}

if os.path.exists(online_sale_path):
    try:
        payload = json.load(open(online_sale_path, "r", encoding="utf-8"))
    except Exception:
        payload = None
    if isinstance(payload, dict):
        doc["onlineSaleTrace"] = {
            "status": payload.get("status"),
            "requestId": payload.get("requestId"),
            "downstreamRequirement": payload.get("downstreamRequirement"),
            "wageringTraceConverged": payload.get("wageringTraceConverged"),
            "wageringTraceElapsedSeconds": payload.get("wageringTraceElapsedSeconds"),
            "settlementRequestTraceConverged": payload.get("settlementRequestTraceConverged"),
            "settlementRequestTraceElapsedSeconds": payload.get("settlementRequestTraceElapsedSeconds"),
        }

if os.path.exists(otlp_path):
    try:
        payload = json.load(open(otlp_path, "r", encoding="utf-8"))
    except Exception:
        payload = None
    if isinstance(payload, dict):
        doc["otlpCorrelation"] = {
            "status": payload.get("status"),
            "requestId": payload.get("requestId"),
            "traceId": payload.get("traceId"),
            "checks": payload.get("checks"),
        }

with open(output_path, "w", encoding="utf-8") as f:
    json.dump(doc, f, indent=2)
PY

echo "[EVIDENCE] bundle=${OUT_DIR}.tar.gz"
