#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

./scripts/run_rollbet_recovery_proof.sh >/tmp/rollbet-leg-state-persistence.log 2>&1
echo "[PASS] roll-bet leg-state persistence evidence: /tmp/rollbet-leg-state-persistence.log"

