#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

./scripts/reconcile_pool_requested_sagas.sh --int001
./scripts/reconcile_settlement_wallet.sh --older-than-minutes 240 --limit 200 --strict

echo "[PASS] reconciliation suite complete."

