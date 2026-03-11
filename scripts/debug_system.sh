#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

show_int001_artifacts() {
  printf '\n=== INT-001 Artifacts ===\n'

  if [[ -f /tmp/int001-wallet.json ]]; then
    if grep -q '"DEBIT"' /tmp/int001-wallet.json; then
      printf '[PASS] Wallet artifact includes DEBIT\n'
    else
      printf '[FAIL] Wallet artifact missing DEBIT\n'
    fi

    if grep -Eq '"(CREDIT|PAYOUT)"' /tmp/int001-wallet.json; then
      printf '[PASS] Wallet artifact includes CREDIT/PAYOUT\n'
    else
      printf '[FAIL] Wallet artifact missing CREDIT/PAYOUT\n'
    fi
  else
    printf '[WARN] Missing /tmp/int001-wallet.json\n'
  fi

  if [[ -s /tmp/int001-settlement.json ]]; then
    printf '[PASS] Settlement artifact exists: /tmp/int001-settlement.json\n'
  else
    printf '[WARN] Missing /tmp/int001-settlement.json\n'
  fi
}

printf '=== Event Pipeline ===\n'
if [[ "${1:-}" == "--int001" ]]; then
  scripts/check_event_pipeline.sh --int001
else
  scripts/check_event_pipeline.sh
fi

printf '\n=== Database State ===\n'
if [[ "${1:-}" == "--int001" ]]; then
  scripts/db_debugger.sh --int001
  show_int001_artifacts
else
  scripts/db_debugger.sh "${1:-}"
fi
