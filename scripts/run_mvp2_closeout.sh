#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

./scripts/run_mvp2_final_signoff.sh
./scripts/generate_release_readiness_doc.sh

echo "[PASS] MVP 2.0 closeout complete."

