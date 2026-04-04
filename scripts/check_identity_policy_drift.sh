#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

MODE="strict"

usage() {
  cat <<'EOF'
Usage: ./scripts/check_identity_policy_drift.sh [--strict|--warn-only]

Checks for identity-policy drift across ADR, event governance, and orchestrator ingress behavior.
EOF
}

while [[ $# -gt 0 ]]; do
  case "$1" in
    --strict)
      MODE="strict"
      shift
      ;;
    --warn-only)
      MODE="warn"
      shift
      ;;
    -h|--help)
      usage
      exit 0
      ;;
    *)
      echo "Unknown argument: $1" >&2
      usage >&2
      exit 1
      ;;
  esac
done

fail_count=0

contains_pattern() {
  local pattern="$1"
  local file="$2"
  if command -v rg >/dev/null 2>&1; then
    rg -q "$pattern" "$file"
  else
    grep -qE "$pattern" "$file"
  fi
}

check_contains() {
  local file="$1"
  local pattern="$2"
  local message="$3"
  if contains_pattern "$pattern" "$file"; then
    printf '[PASS] %s\n' "$message"
  else
    if [[ "$MODE" == "strict" ]]; then
      printf '[FAIL] %s\n' "$message"
      fail_count=$((fail_count + 1))
    else
      printf '[WARN] %s\n' "$message"
    fi
  fi
}

check_contains "docs/adr/ADR-022-orchestrator-identity-policy-lock.md" "Status:\\*\\* (Accepted|Proposed)" "ADR-022 exists with declared status"
check_contains "docs/adr/ADR-022-orchestrator-identity-policy-lock.md" "Tolerant ingress" "ADR-022 documents tolerant ingress policy"
check_contains "docs/adr/ADR-022-orchestrator-identity-policy-lock.md" "Strict internal identity" "ADR-022 documents strict internal identity policy"
check_contains "docs/contracts/events/EVENT-GOVERNANCE.md" "opaque strings" "Event governance declares opaque identifier semantics"
check_contains "docs/contracts/events/EVENT-GOVERNANCE.md" "Orchestrator may map opaque ingress IDs to strict internal keys" "Event governance links tolerant ingress to internal strict mapping"
check_contains "orchestrator-service/orchestrator-messaging-adapter/src/main/java/com/zero/orchestrator/messaging/KafkaWorkflowListener.java" "UUID.nameUUIDFromBytes" "Orchestrator ingress keeps deterministic mapping for non-UUID opaque IDs"

if [[ "$fail_count" -gt 0 ]]; then
  printf '[FAIL] identity policy drift check failed (%s issue(s))\n' "$fail_count"
  exit 1
fi

printf '[PASS] identity policy drift check passed\n'
