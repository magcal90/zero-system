# Task 025: Orchestrator Reliability Guardrails

## Status
Completed.

## Goal
Replace log-and-drop behavior for malformed/unprocessable orchestrator events with DLQ routing that preserves replay context and error reason tagging.

## Scope
- Add orchestrator event DLQ topic to canonical topic registry.
- Introduce Kafka-backed dead-letter publisher for orchestrator listener failures.
- Tag dead-lettered records with reason and source metadata headers.
- Wire listener exception paths (`deserialization`, `validation`, `processing`) to DLQ publisher.
- Extend listener tests to validate dead-letter routing behavior.

## Source Of Truth
1. `tasks/024-mvp-2.0-hardening-slices.md`
2. `orchestrator-service/orchestrator-messaging-adapter/src/main/java/com/zero/orchestrator/messaging/KafkaWorkflowListener.java`
3. `common/common-api/src/main/java/com/zero/common/application/kafka/KafkaTopics.java`

## Deliverables
- `ORCHESTRATOR_EVENT_DLQ` topic constant (`zero.orchestrator.evt.dlq.v1`).
- `WorkflowEventDeadLetterPublisher` contract.
- `KafkaWorkflowEventDeadLetterPublisher` implementation.
- Listener dead-letter wiring with reason tags:
  - `DESERIALIZATION_ERROR`
  - `VALIDATION_ERROR`
  - `PROCESSING_ERROR`
- Listener unit tests covering malformed JSON and validation error routing to DLQ publisher.

## Verification
- Completed:
  - `mvn -pl orchestrator-service/orchestrator-messaging-adapter -am -Dtest=KafkaWorkflowListenerTest -Dsurefire.failIfNoSpecifiedTests=false test`
- Runtime gate:
  - `./scripts/check_event_pipeline.sh --int001`
  - Pass (Kafka topics sampled, connectors `RUNNING`, expected DLQ topics empty).

## Stop Conditions
- Dead-letter records lose original payload or required trace metadata.
- Listener accepts malformed events without DLQ routing.
- Roll-bet happy-path progression regresses.
