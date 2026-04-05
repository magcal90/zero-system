#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

MODE="${1:---strict}"
if [[ "$MODE" != "--strict" && "$MODE" != "--warn-only" ]]; then
  echo "Usage: $0 [--strict|--warn-only]" >&2
  exit 1
fi

echo "[nightly-system-proof] Running MVP2 readiness gate (${MODE})"
./scripts/run_mvp2_readiness_gate.sh "$MODE"

echo "[nightly-system-proof] PASS"
