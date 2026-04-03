#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

echo "[DUP-PROOF] Running duplicate delivery guard test..."
mvn -pl orchestrator-service/orchestrator-messaging-adapter -am \
  -Dtest=KafkaWorkflowListenerTest#duplicateRollBetPlacedDoesNotDuplicateWorkflowProgression \
  -Dsurefire.failIfNoSpecifiedTests=false test >/tmp/dup-proof.log
echo "[DUP-PROOF] PASS"
