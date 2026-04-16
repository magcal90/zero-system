#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

BASE_REF="${1:-${VERIFY_DOCS_BASE_REF:-HEAD~1}}"

echo "[verify-docs] tools/verify-docs.sh"
tools/verify-docs.sh

echo "[verify-docs] python3 scripts/lint_openapi.py"
python3 scripts/lint_openapi.py

echo "[verify-docs] python3 scripts/lint_docs.py"
python3 scripts/lint_docs.py

echo "[verify-docs] python3 scripts/generate_annotations_docs.py --check"
python3 scripts/generate_annotations_docs.py --check

echo "[verify-docs] scripts/check_contract_drift_guard.sh ${BASE_REF}"
./scripts/check_contract_drift_guard.sh "${BASE_REF}"

echo "[verify-docs] scripts/check_event_contract_compatibility.py --base-ref ${BASE_REF}"
python3 scripts/check_event_contract_compatibility.py --base-ref "${BASE_REF}"

echo "[verify-docs] PASS"
