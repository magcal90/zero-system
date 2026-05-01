#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

echo "[runtime-smoke] Running critical smoke scenario: INT-001"
./scripts/run_int001_happy_path.sh

echo "[runtime-smoke] Running online-sale request trace smoke"
./scripts/run_online_sale_trace_smoke.sh

echo "[runtime-smoke] Running focused roll-bet runtime proof"
./scripts/run_rollbet_runtime_proof.sh

echo "[runtime-smoke] PASS"
