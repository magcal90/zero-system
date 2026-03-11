# Failure, DLQ, and Replay Strategy (Kafka)

## Topics & DLQs
For each topic, create `.dlq`:
- zero.wagering.cmd.v1 → zero.wagering.cmd.v1.dlq
- zero.wallet.evt.v1 → zero.wallet.evt.v1.dlq
- zero.pool.evt.v1 → zero.pool.evt.v1.dlq
- zero.settlement.evt.v1 → zero.settlement.evt.v1.dlq
- zero.event.evt.v1 → zero.event.evt.v1.dlq

Use `docs/contracts/events/event-catalog.yaml` as the source of active topics.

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

## Local Diagnostics
Use the local Kafka diagnostics to validate active topics and expected DLQs:

```bash
./scripts/check_event_pipeline.sh --strict
```

For the INT-001 bounded workflow:

```bash
./scripts/check_event_pipeline.sh --int001
```

These checks derive expected topics from `docs/contracts/events/event-catalog.yaml` or the INT-001 subset, then report:
- connector health
- expected `.dlq` topic existence
- whether any expected `.dlq` topic has accumulated messages
