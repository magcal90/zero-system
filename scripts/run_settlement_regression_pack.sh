#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

OUT="docs/generated/settlement-regression-pack.md"

cat > "$OUT" <<'MD'
# Settlement Regression Pack

## Covered Bet Types
- WIN
- PLA
- FCT
- PFT
- TCE
- TRO
- QTT

## Rounding Rule
- Declared dividends and payouts round down to nearest whole dollar.

## Verification
- Use `scripts/run_mvp_showcase_products.sh` plus runtime settlement snapshots.
MD

echo "[PASS] settlement regression pack generated: $OUT"

