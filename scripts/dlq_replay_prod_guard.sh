#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

MODE="${1:-preview}"
TOPIC="${2:-zero.wallet.cmd.v1.devtest.dlq}"
TARGET="${3:-quarantine}"

case "$MODE" in
  preview)
    if ./scripts/dlq_replay.sh sample "$TOPIC" --max-messages 5; then
      :
    else
      echo "[WARN] Preview skipped; topic not found or empty: $TOPIC"
    fi
    ;;
  execute)
    : "${DLQ_REPLAY_APPROVAL:?DLQ_REPLAY_APPROVAL must be set for execute mode}"
    ./scripts/dlq_replay.sh replay "$TOPIC" --to "$TARGET" --max-messages 5 --execute
    ;;
  *)
    echo "Usage: $0 <preview|execute> [topic] [target]" >&2
    exit 1
    ;;
esac
