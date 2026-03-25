#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

./scripts/debug_system.sh --int001
./scripts/check_event_pipeline.sh --int001
./scripts/db_debugger.sh --int001 >/tmp/data-visibility-db.txt 2>&1 || true
./scripts/bet_timeline.sh --int001 >/tmp/data-visibility-bet-timeline.txt 2>&1 || true

echo "[PASS] data visibility demo pack artifacts:"
echo "  - /tmp/data-visibility-db.txt"
echo "  - /tmp/data-visibility-bet-timeline.txt"

