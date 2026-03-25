#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

./scripts/run_int001_happy_path.sh >/tmp/check-runtime-slo-v2-int001.log 2>&1
./scripts/check_runtime_slo.sh --int001
./scripts/check_consumer_lag_slo.sh --warn-only --scope all
./scripts/check_outbox_backlog.sh --warn-only --scope all

echo "[PASS] runtime SLO v2 checks complete."
