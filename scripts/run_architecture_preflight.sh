#!/usr/bin/env bash
set -euo pipefail

ROOT_MODULES="${ROOT_MODULES:-pool-service,wagering-service,wallet-service,event-service,event-info-service,settlement-service,dividend-service,orchestrator-service,notification-service,sale-terminal-service,online-sale-service}"

echo "[arch-preflight] Ignored Java source safety check..."
./scripts/check_ignored_java_sources.sh

echo "[arch-preflight] Scope-aware test library dependency check..."
python3 scripts/check_test_lib_scope.py --roots "${ROOT_MODULES}"

echo "[arch-preflight] Full architecture enforcement gate..."
./scripts/run_architecture_enforcement_gate.sh

echo "[arch-preflight] PASS"
