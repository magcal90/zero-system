#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

OUT="${OUT:-/tmp/db-migration-hygiene.txt}"

{
  echo "Flyway/Liquibase migration inventory:"
  if command -v rg >/dev/null 2>&1; then
    rg --files | rg "db/migration|flyway|liquibase|V[0-9]+__.*\\.sql" || true
  else
    find . -type f | grep -E "db/migration|flyway|liquibase|V[0-9]+__.*\\.sql" || true
  fi
} > "$OUT"

echo "[PASS] db migration hygiene report: $OUT"
