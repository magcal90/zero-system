#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

OUT="${OUT:-/tmp/ordering-guarantees-audit.txt}"

if command -v rg >/dev/null 2>&1; then
  rg -n "partitionKey|correlationId|aggregateId" common -g"*.java" > "$OUT" || true
else
  grep -R -nE "partitionKey|correlationId|aggregateId" common --include='*.java' > "$OUT" || true
fi
./scripts/run_out_of_order_leg_proof.sh >> "$OUT" 2>&1

echo "[PASS] ordering guarantees audit: $OUT"
