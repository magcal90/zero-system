# Events, Contracts, And Consistency

## Durable Fact Rule

Durable cross-service facts must follow:

1. write business state
2. write outbox record atomically
3. let Debezium publish to Kafka

Do not bypass this path for events that matter to correctness.

Canonical sources:

- `docs/contracts/events/README.md`
- `docs/contracts/events/EVENT-GOVERNANCE.md`
- `docs/contracts/events/event-catalog.yaml`
- `docs/contracts/events/event-envelope.yaml`

## Event Semantics

Kafka is for facts that already happened, not a substitute for immediate RPC.

Examples of durable facts include:

- ticket issuance
- wallet debits and credits
- pool acceptance and closure
- race result publication
- dividend declaration
- bet settlement
- wallet credit requests

## Naming And Compatibility

Use the governed topic and event naming rules. The event catalog and compatibility
policy remain normative even when a producer and consumer eventually live in the
same deployable.

## Consistency And Idempotency

Event consumers must assume:

- duplicates can happen
- replay can happen
- ordering guarantees are scoped, not global

Read together:

- `docs/adr/ADR-001-Events-And-Outbox.md`
- `docs/adr/ADR-010-Message-Delivery-Guarantees.md`
- `docs/adr/ADR-018-cdc-outbox-standard.md`

