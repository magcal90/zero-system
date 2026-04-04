#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

ADR_FILE="docs/adr/ADR-022-orchestrator-identity-policy-lock.md"
GOV_FILE="docs/contracts/events/EVENT-GOVERNANCE.md"
LISTENER_FILE="orchestrator-service/orchestrator-messaging-adapter/src/main/java/com/zero/orchestrator/messaging/KafkaWorkflowListener.java"

fail() {
  echo "[FAIL] $1" >&2
  exit 1
}

contains_pattern() {
  local pattern="$1"
  local file="$2"
  if command -v rg >/dev/null 2>&1; then
    rg -n "$pattern" "$file" >/dev/null
  else
    grep -nE "$pattern" "$file" >/dev/null
  fi
}

[[ -f "$ADR_FILE" ]] || fail "Missing ADR: $ADR_FILE"
[[ -f "$GOV_FILE" ]] || fail "Missing governance file: $GOV_FILE"
[[ -f "$LISTENER_FILE" ]] || fail "Missing listener file: $LISTENER_FILE"

contains_pattern "Orchestrator Identity Policy Lock" "$GOV_FILE" || fail "Governance section missing in $GOV_FILE"
contains_pattern "ADR-022-orchestrator-identity-policy-lock.md" "$GOV_FILE" || fail "ADR-022 reference missing in $GOV_FILE"
contains_pattern "UUID\.nameUUIDFromBytes" "$LISTENER_FILE" || fail "Deterministic fallback UUID mapping missing in $LISTENER_FILE"
contains_pattern "requiredUuid\(" "$LISTENER_FILE" || fail "requiredUuid ingress parser missing in $LISTENER_FILE"

echo "[PASS] Orchestrator identity policy lock is consistent (ADR + governance + listener semantics)."
