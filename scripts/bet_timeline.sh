#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

if [[ $# -ne 1 ]]; then
  printf 'Usage: %s <bet-or-correlation-id|--int001>\n' "$0" >&2
  exit 1
fi

if [[ "$1" == "--int001" ]]; then
  printf '=== Timeline for INT-001 ===\n'
  scripts/bet_trace.sh --int001
  printf '\n=== INT-001 Kafka Samples ===\n'
  MAX_MESSAGES=1 scripts/check_event_pipeline.sh --int001 || true
  exit 0
fi

IDENTIFIER="$1"

printf '=== Timeline for %s ===\n' "$IDENTIFIER"
scripts/bet_trace.sh "$IDENTIFIER"

printf '\n=== Kafka Samples ===\n'
MAX_MESSAGES=1 scripts/check_event_pipeline.sh || true
