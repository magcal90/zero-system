# ID Compatibility Window (Slice 101)

## Purpose
Define the controlled migration window for mixed UUID/ULID identifiers and the exit criteria to close UUID-only assumptions safely.

## Scope
- Applies to opaque cross-service IDs: `requestId`, `correlationId`, `ticketId`, `betId`, `workflowId`, `rollBetId`.
- Applies to API payloads, Kafka JSON event payloads, outbox payloads, and replay tooling.
- Does not change internal persistence types that are intentionally UUID-backed in a bounded context.

## Policy
1. Ingress compatibility:
- Producers may emit UUID or ULID-form IDs for opaque fields.
- Consumers must not reject purely due to non-UUID format for opaque fields.

2. Internal strictness:
- Services may normalize external opaque IDs into strict internal keys where needed for storage/indexing.
- Normalization behavior must be deterministic and documented at the owning service boundary.

3. Contract posture:
- OpenAPI and event contracts must not declare `format: uuid` for opaque fields.
- Keep strict UUID constraints only where the boundary explicitly requires UUID semantics.

## Migration Window
- Start: 2026-03-26
- End condition: all blockers below are closed and two consecutive strict readiness runs pass.

## Exit Criteria
- `python3 scripts/check_event_contract_compatibility.py` passes.
- `./scripts/check_event_catalog_idempotency.sh` passes.
- Contract tests pass with mixed-format fixtures:
  - `mvn -pl tests/contract-tests -am test -DskipITs`
- No unresolved UUID-only parser assumptions in active runtime listeners/controllers.

## UUID-Only Blockers (Must Be Zero at Close)
- Runtime parsers that require UUID where field is documented as opaque.
- OpenAPI/event contracts that still enforce UUID format for opaque IDs.
- Replay/reconciliation scripts that cast opaque IDs to UUID.

## Rollback
- ID generation strategy remains configurable.
- Roll back by switching generator mode to UUID and re-running readiness checks.

