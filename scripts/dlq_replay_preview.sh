#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

topic="${1:-zero.wallet.cmd.v1.devtest.dlq}"
match="${2:-}"

if [[ -n "$match" ]]; then
  ./scripts/dlq_replay.sh sample "$topic" --match "$match" --max-messages 5
else
  ./scripts/dlq_replay.sh sample "$topic" --max-messages 5
fi

echo "[PASS] DLQ preview complete (dry-run only)."

