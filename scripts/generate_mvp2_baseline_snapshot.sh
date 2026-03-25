#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

STAMP="$(date -u +%Y-%m-%d)"
OUT="docs/generated/mvp2-baseline-lock-${STAMP}.md"

{
  echo "# MVP 2.0 Baseline Lock (${STAMP})"
  echo
  echo "## Core Commands"
  echo "- \`./scripts/run_mvp2_final_signoff.sh\`"
  echo "- \`./scripts/run_mvp2_readiness_gate.sh --strict\`"
  echo
  echo "## Known Artifacts"
  for path in \
    /tmp/mvp2-final-signoff-summary.json \
    /tmp/runtime-slo-summary.json \
    /tmp/runtime-chaos-pack-summary.json \
    /tmp/settlement-wallet-reconciliation.json \
    /tmp/dlq-cert-summary.json \
    /tmp/int001-latency.json; do
    if [[ -f "$path" ]]; then
      echo "- \`${path}\`"
    else
      echo "- \`${path}\` (missing)"
    fi
  done
  echo
  echo "## Delta Rules"
  echo "1. Any strict-gate failure after this baseline is a regression."
  echo "2. New warnings in outbox/lag checks require explicit sign-off."
  echo "3. Chaos pack must remain PASS for all bounded drills."
} > "$OUT"

echo "[BASELINE] ${OUT}"

