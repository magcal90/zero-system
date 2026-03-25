#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

OUT="docs/generated/mvp2-release-readiness.md"
STAMP="$(date -u +%Y-%m-%dT%H:%M:%SZ)"

{
  echo "# MVP 2.0 Release Readiness"
  echo
  echo "Generated: ${STAMP}"
  echo
  echo "## Required Artifacts"
  for path in \
    /tmp/mvp2-final-signoff-summary.json \
    /tmp/runtime-chaos-pack-summary.json \
    /tmp/runtime-slo-summary.json \
    /tmp/settlement-wallet-reconciliation.json; do
    if [[ -f "$path" ]]; then
      echo "- [x] ${path}"
    else
      echo "- [ ] ${path}"
    fi
  done
} > "$OUT"

echo "[PASS] release readiness doc: $OUT"

