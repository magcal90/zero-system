#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

docker compose exec -T postgres psql -U postgres -d notification -At -F $'\t' \
  -c "SELECT status, channel, count(*) FROM notification GROUP BY status, channel ORDER BY status, channel;" \
  > /tmp/notification-observability.tsv

echo "[PASS] notification observability snapshot: /tmp/notification-observability.tsv"

