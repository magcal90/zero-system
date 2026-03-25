#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

OUT_DIR="${OUT_DIR:-/tmp/db-schema-drift}"
mkdir -p "$OUT_DIR"

declare -a DBS=("event_service" "wagering" "pool_service" "dividend_service" "settlement_service" "wallet_service" "notification")

for db in "${DBS[@]}"; do
  docker compose exec -T postgres pg_dump -U postgres -d "$db" --schema-only > "${OUT_DIR}/${db}.sql"
  sha256sum "${OUT_DIR}/${db}.sql" > "${OUT_DIR}/${db}.sha256"
done

echo "[PASS] db schema drift snapshots: ${OUT_DIR}"

