#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

if [[ $# -ne 1 ]]; then
  printf 'Usage: %s <bet-or-correlation-id|--int001>\n' "$0" >&2
  exit 1
fi

if [[ "$1" == "--int001" ]]; then
  printf 'Tracing INT-001 identifiers\n'
  scripts/db_debugger.sh --int001
  exit 0
fi

IDENTIFIER="$1"

printf 'Tracing identifier: %s\n' "$IDENTIFIER"
scripts/db_debugger.sh "$IDENTIFIER"
