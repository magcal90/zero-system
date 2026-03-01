# ADR-018: CDC Outbox Standard

**Status:** Proposed  
**Date:** 2026-02-28

## Context
Zero System services publish domain events for cross-service workflows. We need a single, repeatable pattern for transactional event emission that avoids dual-write risk and keeps event contracts stable across services.

Prior implementations included service-level outbox relays and direct Kafka producers in some domains. The platform now standardizes on Debezium CDC for outbox publication from PostgreSQL.

## Decision
Adopt a repository-wide CDC outbox standard:

- **Transactional write rule**
  - A service must persist business state changes and its outbox row in the same database transaction.
  - Services do not publish those domain events directly to Kafka in application code.

- **Outbox table contract**
  - Preferred table: `outbox_event` (service schema/table qualification allowed).
  - Outbox schema definition (minimum):
    - `id UUID PRIMARY KEY`
    - `aggregate_type VARCHAR(...) NOT NULL`
    - `aggregate_id VARCHAR(...) NOT NULL`
    - `event_type VARCHAR(...) NOT NULL`
    - `topic VARCHAR(...) NOT NULL`
    - `payload JSONB|TEXT NOT NULL`
    - `created_at TIMESTAMP NOT NULL`
    - `headers JSONB|TEXT NULL`
  - Required columns:
    - `id` (UUID, PK)
    - `aggregate_type` (varchar)
    - `aggregate_id` (varchar)
    - `event_type` (varchar)
    - `topic` (varchar)
    - `payload` (json/text)
    - `created_at` (timestamp)
    - `headers` (json/text, optional)
  - Recommended indexes: `(created_at)`, `(aggregate_id)`.

- **Debezium connector rule**
  - Use Debezium Postgres connector with logical decoding.
  - Scope capture with `table.include.list` to the outbox table only.
  - Use Outbox Event Router SMT:
    - Route by outbox `topic` column.
    - Use outbox `id` as event id.
    - Use outbox `aggregate_id` as Kafka key (`key = aggregate_id`).
    - Use outbox `payload` as event value.

- **Topic column rule**
  - `topic` must contain the final canonical Kafka topic name.
  - Connector configuration must route by this field; no static topic override for outbox events.
  - Values must align with shared topic constants and ADR-010 naming conventions.

- **Event encoding rule**
  - Debezium CDC outbox emits **JSON only** payloads.
  - gRPC/protobuf remains for synchronous service-to-service calls and is not the default CDC payload format.

- **Topic naming and ownership**
  - Outbox `topic` value must use canonical topic constants and follow ADR-010 conventions.
  - No hardcoded topic literals in business code for CDC outbox events.

- **Consumer idempotency requirement**
  - Consumers of CDC outbox events must be idempotent.
  - Duplicate deliveries must be handled as no-op using event identity (`id`) and/or business idempotency keys.
  - State transitions must be safe under at-least-once delivery semantics.

- **Cleanup policy**
  - Outbox rows are not deleted by Debezium automatically.
  - Each service/database must define scheduled retention cleanup with explicit TTL (default recommendation: 7-30 days in non-prod, policy-driven in prod).
  - Cleanup must delete only rows older than retention threshold and must not race with active replication lag.
  - If required by compliance/audit, archive before delete.

- **Operations rule**
  - Local and non-prod environments must provide repeatable connector registration scripts.
  - Connector status and lag must be observable.

## Consequences
- Eliminates dual-write inconsistencies between DB state and emitted events.
- Standardizes CDC behavior across services and simplifies operations.
- Keeps event routing dynamic by topic column while preserving canonical naming.
- Requires logical replication settings and Kafka Connect/Debezium infrastructure.

## Alternatives Considered
- **Direct Kafka publish in service transaction paths**
  - Rejected: cannot atomically commit DB state and Kafka message without higher complexity and still risks dual-write failures.

- **Custom polling outbox publisher jobs**
  - Rejected as default: duplicates infrastructure already provided by Debezium and increases service-specific operational burden.

- **Protobuf payloads emitted directly by Debezium**
  - Rejected for baseline standard: Debezium outbox routing is simpler and more interoperable with JSON payload contracts.

## Related ADRs
- ADR-001: Events and Outbox Strategy
- ADR-008: Correlation & Tracking Identifiers
- ADR-010: Message Delivery Guarantees, Idempotency, and Topic Conventions
- ADR-015: Configuration and Deployment Strategy
