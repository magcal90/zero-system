#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

OUT="${OUT:-/tmp/ordering-guarantees-audit.txt}"

rg -n "partitionKey|correlationId|aggregateId" common -g"*.java" > "$OUT" || true
./scripts/run_out_of_order_leg_proof.sh >> "$OUT" 2>&1

echo "[PASS] ordering guarantees audit: $OUT"

