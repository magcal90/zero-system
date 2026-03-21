# Task 019: MVP 2.0 WS-1 Roll-Bet End-to-End Wiring

## Status
Completed on 2026-03-21.

## Goal
Move roll-bet from partial orchestration to a runtime-proven, event-driven end-to-end flow.

## Scope
- Ensure roll-bet start is emitted from wagering path as canonical event.
- Wire orchestrator progression from Kafka events (not manual REST-only progression).
- Publish and verify `roll-bet.continued.v1` and terminal `roll-bet.completed.v1` / failure event.
- Add idempotency and duplicate-handling coverage for roll progression messages.

## Source Of Truth
1. `tasks/018-mvp-2.0-10-day-plan.md` (WS-1)
2. `docs/architecture/MVP-BOUNDARY.md`
3. `docs/contracts/events/`
4. `docs/generated/roll-bet-sequence.puml`
5. `docs/generated/diagram-findings.md`

## Deliverables
- Updated roll-bet producer/consumer wiring in relevant services.
- Integration test scenario covering start -> continued -> completed/failed.
- Correlation trace evidence captured in runtime logs/artifacts.
- Runbook note for the new roll-bet runtime proof path.

## Verification
- `mvn -pl orchestrator-service,wagering-service test`
- `./scripts/verify_runtime_mvp.sh` (or follow-up MVP 2.0 runner once added)
- `./scripts/check_event_pipeline.sh --int001`

## Progress Update (2026-03-21)
- Implemented canonical roll-bet start publishing from wagering (`roll-bet.placed.v1`) via outbox.
- Implemented orchestrator Kafka consumption for:
  - `roll-bet.placed.v1` / legacy `roll-bet-placed` on `zero.wagering.evt.v1`
  - `leg.settled.v1` / legacy `leg.settled` on `zero.settlement.evt.v1`
- Implemented settlement emission of `leg.settled.v1` via outbox as async progression trigger.
- Activated `leg-settled` contract status in:
  - `docs/contracts/events/leg-settled.yaml`
  - `docs/contracts/events/event-catalog.yaml`

Targeted tests executed and passing:
- `mvn -pl wagering-service/wagering-domain/wagering-application-service -am -Dtest=PlaceBetApplicationServiceTest,PlaceBetSagaWalletFailureIntegrationTest -Dsurefire.failIfNoSpecifiedTests=false test -DskipITs`
- `mvn -pl wagering-service/wagering-messaging -am -Dtest=OutboxPublishingWageringEventGatewayTest -Dsurefire.failIfNoSpecifiedTests=false test -DskipITs`
- `mvn -pl settlement-service/settlement-domain/settlement-application-service -am -Dtest=SettlementProcessingServiceTest -Dsurefire.failIfNoSpecifiedTests=false test -DskipITs`
- `mvn -pl settlement-service/settlement-messaging -am -Dtest=OutboxPublishingSettlementEventGatewayTest -Dsurefire.failIfNoSpecifiedTests=false test -DskipITs`
- `mvn -pl orchestrator-service/orchestrator-messaging -am -Dtest=KafkaWorkflowListenerTest -Dsurefire.failIfNoSpecifiedTests=false test -DskipITs`

Open item to close this slice:
- Dedicated runtime proof executed successfully:
  - `MAX_WAIT_SECONDS=300 BOOT_WAIT_SECONDS=240 ./scripts/run_rollbet_runtime_proof.sh`
  - Artifact files:
    - `/tmp/rollbet-orchestrator-events.log`
    - `/tmp/rollbet-workflow.json`
  - Verified chain: `roll-bet.placed.v1 -> roll-bet.continued.v1 -> roll-bet.completed.v1`

## Stop Conditions
- Progression still requires manual REST calls for the main demo path.
- Missing idempotency handling for duplicate leg/progression events.
- Contract drift without matching docs updates in `docs/contracts/events/`.
