# Task 034: Orchestrator Outbox Migration

## Status
Completed.

## Goal
Align orchestrator workflow event publication with the standardized CDC Debezium outbox path.

## Scope
- Replace direct `KafkaTemplate` business-event publish path with outbox persistence.
- Add orchestrator connector manifest/runtime wiring.
- Keep existing event contracts and identifiers stable.

## Acceptance
- Orchestrator business events are emitted via outbox + Debezium.
- Connector/runtime checks include orchestrator emitter path.
- Runtime proof (`run_rollbet_runtime_proof.sh`) now waits for orchestrator outbox table readiness, registers/validates the orchestrator connector, and confirms downstream orchestrator events.

## Regression Gate
- `mvn -pl orchestrator-service -am test`
- `./scripts/run_rollbet_runtime_proof.sh`
- `./scripts/check_event_pipeline.sh --int001`
