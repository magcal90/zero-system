#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

if command -v rg >/dev/null 2>&1; then
  SEARCH_TOOL="rg"
else
  SEARCH_TOOL="grep"
fi

FORBIDDEN_KEYS_REGEX='betId|ticketId|requestId|correlationId|workflowId|walletId|accountId|raceId|userId|customerId'
FORBIDDEN_TAG_CALL_REGEX="\\.tag\\(\\s*\\\"(${FORBIDDEN_KEYS_REGEX})\\\"|\\.tags\\(\\s*\\\"(${FORBIDDEN_KEYS_REGEX})\\\""

echo "=== Metrics Label Cardinality Check ==="
echo "Forbidden metric label keys: ${FORBIDDEN_KEYS_REGEX}"

if [[ "$SEARCH_TOOL" == "rg" ]]; then
  if rg -n --glob '**/*.java' "${FORBIDDEN_TAG_CALL_REGEX}" . >/tmp/metrics-label-cardinality.out 2>/dev/null; then
    echo "[FAIL] high-cardinality metric label key detected:"
    cat /tmp/metrics-label-cardinality.out
    exit 1
  fi
else
  if grep -R -nE --include='*.java' "${FORBIDDEN_TAG_CALL_REGEX}" . >/tmp/metrics-label-cardinality.out 2>/dev/null; then
    echo "[FAIL] high-cardinality metric label key detected:"
    cat /tmp/metrics-label-cardinality.out
    exit 1
  fi
fi

echo "[PASS] no forbidden high-cardinality metric label keys found"
