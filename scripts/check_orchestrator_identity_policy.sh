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

[[ -f "$ADR_FILE" ]] || fail "Missing ADR: $ADR_FILE"
[[ -f "$GOV_FILE" ]] || fail "Missing governance file: $GOV_FILE"
[[ -f "$LISTENER_FILE" ]] || fail "Missing listener file: $LISTENER_FILE"

rg -n "Orchestrator Identity Policy Lock" "$GOV_FILE" >/dev/null || fail "Governance section missing in $GOV_FILE"
rg -n "ADR-022-orchestrator-identity-policy-lock.md" "$GOV_FILE" >/dev/null || fail "ADR-022 reference missing in $GOV_FILE"
rg -n "UUID\.nameUUIDFromBytes" "$LISTENER_FILE" >/dev/null || fail "Deterministic fallback UUID mapping missing in $LISTENER_FILE"
rg -n "requiredUuid\(" "$LISTENER_FILE" >/dev/null || fail "requiredUuid ingress parser missing in $LISTENER_FILE"

echo "[PASS] Orchestrator identity policy lock is consistent (ADR + governance + listener semantics)."

