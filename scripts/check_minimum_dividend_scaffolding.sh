#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

if command -v rg >/dev/null 2>&1; then
  rg -n "DIVIDEND_MINIMUM_ENABLED|DIVIDEND_MINIMUM_AMOUNT|DIVIDEND_MINIMUM_POOL_TYPES" \
    dividend-service/dividend-api/src/main/resources/application.yml
else
  grep -nE "DIVIDEND_MINIMUM_ENABLED|DIVIDEND_MINIMUM_AMOUNT|DIVIDEND_MINIMUM_POOL_TYPES" \
    dividend-service/dividend-api/src/main/resources/application.yml
fi

echo "[PASS] minimum dividend feature-flag scaffolding is present."
