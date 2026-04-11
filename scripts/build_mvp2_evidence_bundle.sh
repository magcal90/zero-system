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

tar -czf "${OUT_DIR}.tar.gz" -C /tmp "$(basename "${OUT_DIR}")"
cat > /tmp/mvp2-evidence-latest.json <<EOF
{
  "generatedAt": "$(date -u +%Y-%m-%dT%H:%M:%SZ)",
  "bundlePath": "${OUT_DIR}.tar.gz",
  "exists": true
}
EOF
echo "[EVIDENCE] bundle=${OUT_DIR}.tar.gz"
