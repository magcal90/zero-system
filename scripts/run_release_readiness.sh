#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

MODE="${1:---strict}"
if [[ "$MODE" != "--strict" && "$MODE" != "--warn-only" ]]; then
  echo "Usage: $0 [--strict|--warn-only]" >&2
  exit 1
fi

echo "[release-readiness] Verifying docs/contracts"
./scripts/verify-docs.sh "${VERIFY_DOCS_BASE_REF:-HEAD~1}"

echo "[release-readiness] Running architecture gate"
./scripts/run_architecture_enforcement_gate.sh

echo "[release-readiness] Running runtime readiness gate (${MODE})"
./scripts/run_mvp2_readiness_gate.sh "$MODE"

echo "[release-readiness] PASS"
