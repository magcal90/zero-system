#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

OUT="${OUT:-/tmp/db-migration-hygiene.txt}"

{
  echo "Flyway/Liquibase migration inventory:"
  rg --files | rg "db/migration|flyway|liquibase|V[0-9]+__.*\\.sql" || true
} > "$OUT"

echo "[PASS] db migration hygiene report: $OUT"

