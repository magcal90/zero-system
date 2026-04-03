#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

echo "[ORDER-PROOF] Running out-of-order leg settlement guard test..."
mvn -pl orchestrator-service/orchestrator-messaging-adapter -am \
  -Dtest=KafkaWorkflowListenerTest#routesOutOfOrderLegSettlementToDeadLetter \
  -Dsurefire.failIfNoSpecifiedTests=false test >/tmp/order-proof.log
echo "[ORDER-PROOF] PASS"
