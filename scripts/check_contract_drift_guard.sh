#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

BASE_REF="${1:-origin/dev}"

changed="$(git diff --name-only "$BASE_REF"...HEAD || true)"
openapi_changed=0
events_changed=0
impl_touched=0
tests_touched=0

while IFS= read -r f; do
  [[ -n "$f" ]] || continue
  [[ "$f" == docs/specs/openapi/* ]] && openapi_changed=1
  [[ "$f" == docs/contracts/events/* ]] && events_changed=1
  [[ "$f" == *"/src/main/"* || "$f" == *"-service/"*".java" ]] && impl_touched=1
  [[ "$f" == *"/src/test/"* || "$f" == tests/* ]] && tests_touched=1
done <<< "$changed"

if [[ $((openapi_changed + events_changed)) -gt 0 && "$impl_touched" -eq 0 ]]; then
  echo "[FAIL] Contract changed but no implementation files changed."
  exit 1
fi

if [[ $((openapi_changed + events_changed)) -gt 0 && "$tests_touched" -eq 0 ]]; then
  echo "[FAIL] Contract changed but no tests changed."
  exit 1
fi

echo "[PASS] Contract drift guard passed."

