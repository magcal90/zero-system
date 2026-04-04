#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

on_error() {
  local rc="$?"
  echo "[DUP-PROOF][FAIL] Duplicate replay test failed. Tail of /tmp/dup-proof.log:" >&2
  tail -n 120 /tmp/dup-proof.log >&2 || true
  exit "$rc"
}
trap on_error ERR

echo "[DUP-PROOF] Running duplicate delivery guard test..."
mvn -pl orchestrator-service/orchestrator-messaging-adapter -am \
  -Dtest=KafkaWorkflowListenerTest#duplicateRollBetPlacedDoesNotDuplicateWorkflowProgression \
  -Dsurefire.failIfNoSpecifiedTests=false test >/tmp/dup-proof.log
echo "[DUP-PROOF] PASS"
