#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

rg -n "DIVIDEND_MINIMUM_ENABLED|DIVIDEND_MINIMUM_AMOUNT|DIVIDEND_MINIMUM_POOL_TYPES" \
  dividend-service/dividend-application/src/main/resources/application.yml

echo "[PASS] minimum dividend feature-flag scaffolding is present."

