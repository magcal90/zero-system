# Task 026: Cross-Service Idempotency and Ordering

## Status
Completed (phase-1 hardening focused on roll-bet orchestration path).

## Goal
Ensure duplicate delivery remains idempotent while out-of-order leg progression is rejected with traceable handling.

## Scope
- Enforce strict sequential leg progression in orchestrator workflow aggregate.
- Keep duplicate `leg.settled` behavior idempotent (no extra progression/events).
- Ensure out-of-order leg events are routed to dead-letter handling through listener error path.
- Verify runtime roll-bet scenario still succeeds.

## Source Of Truth
1. `tasks/024-mvp-2.0-hardening-slices.md`
2. `orchestrator-service/orchestrator-domain/orchestrator-domain-core/src/main/java/com/zero/orchestrator/domain/model/Workflow.java`
3. `orchestrator-service/orchestrator-messaging-adapter/src/main/java/com/zero/orchestrator/messaging/KafkaWorkflowListener.java`

## Deliverables
- Sequential guard in `Workflow.recordLegSettled(...)`:
  - reject leg numbers greater than `currentLeg + 1`
  - continue to ignore already-processed duplicate legs (`legNumber <= currentLeg`)
- Tests added:
  - domain: out-of-order leg rejection
  - app service: duplicate leg idempotency + out-of-order failure
  - messaging: out-of-order `leg.settled` dead-letter routing

## Verification
- `mvn -pl orchestrator-service/orchestrator-domain/orchestrator-domain-core,orchestrator-service/orchestrator-domain/orchestrator-usecase,orchestrator-service/orchestrator-messaging-adapter -am -Dtest=WorkflowTest,WorkflowServiceTest,KafkaWorkflowListenerTest -Dsurefire.failIfNoSpecifiedTests=false test`
- `./scripts/run_rollbet_runtime_proof.sh`
  - pass (`workflowId` resolved and proof artifacts produced).

## Stop Conditions
- Any duplicate leg event mutates workflow state or emits additional progression events.
- Any out-of-order leg event advances workflow state.
- Roll-bet runtime proof fails on baseline happy-path flow.
