# Failure, DLQ, and Replay Strategy (Kafka)

## Topics & DLQs
For each topic, create `.dlq`:
- wagering.bet-commands → wagering.bet-commands.dlq
- wallet.events → wallet.events.dlq
- pool.events → pool.events.dlq
- settlement.events → settlement.events.dlq
- event-lifecycle.events → event-lifecycle.events.dlq

## Retention
Primary: 7d, DLQ: 30d. Consider compaction where keys are idempotent.

## Producers
Transactional Outbox; at-least-once.

## Consumers
Idempotent; bounded retries (e.g., 5), then DLQ; schema validation.

## Replay
1) Root cause fixed
2) Move DLQ → quarantine
3) Dry-run consumers against quarantine
4) Then replay to original or call compensations

## Observability
Lag dashboards, DLQ alerts, traceId propagation.
