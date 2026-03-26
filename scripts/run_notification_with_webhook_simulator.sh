#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

PORT="${PORT:-18091}"
LOG_FILE="${LOG_FILE:-/tmp/webhook-simulator.log}"

./scripts/run_webhook_simulator.sh >/tmp/webhook-simulator-stdout.log 2>&1 &
SIM_PID=$!
trap 'kill ${SIM_PID} >/dev/null 2>&1 || true' EXIT
sleep 1

./scripts/run_notification_runtime_proof.sh
echo "[PASS] notification simulator log: ${LOG_FILE}"

