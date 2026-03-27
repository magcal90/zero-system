# Task 114: JSON Kafka Contract Standardization Execution

## Status
Completed.

## Goal
Close the remaining execution gap from Task 011 and lock JSON-first Kafka contract governance in docs/tooling.

## Scope
1. Finalize ADR/docs updates that declare JSON as canonical for Kafka event contracts.
2. Ensure `docs/contracts/events/` is the authoritative Kafka contract source in governance docs.
3. Identify and record any residual protobuf-for-Kafka dependency as explicit migration debt.

## Source Of Truth
1. `tasks/011-json-kafka-contract-standardization.md`
2. `docs/contracts/events/EVENT-GOVERNANCE.md`
3. `docs/adr/ADR-index.md` and related ADR entries
4. `common-proto/` usage references

## Deliverables
- Closure updates for Task 011 with concrete status/evidence.
- Governance/docs alignment for JSON-first Kafka posture.
- Explicit backlog list for any remaining protobuf/Kafka coupling.

## Verification
- `python3 scripts/check_event_contract_compatibility.py`
- `./scripts/check_event_catalog_idempotency.sh`
- `rg -n "protobuf|JSON" docs/contracts/events docs/adr common-proto`

## Delivered
1. Closed ADR alignment gap by marking ADR-021 accepted and syncing ADR index status.
2. Closed Task 011 as completed with concrete verification commands and evidence linkage.
3. Re-validated event contract governance tooling checks (`check_event_contract_compatibility`, `check_event_catalog_idempotency`) on current HEAD.
4. Updated `common-proto` module guidance so it no longer references removed Kafka `events/` protobuf folders and now explicitly blocks new Kafka contracts in `common-proto`.
5. Recorded remaining residual protobuf-for-Kafka migration debt as explicit backlog below.

## Residual Migration Debt (Tracked)
1. Historical ADR wording cleanup:
   - `docs/adr/ADR-016-testing-and-certification-framework.md` still includes broad "protobuf-based contract tests" wording without Kafka/gRPC scope split.
   - `docs/adr/ADR-008-Correlation-Tracking.md` still references "protobuf schemas" in generalized language.
2. Compatibility metadata retirement:
   - `schemaRef` remains optional legacy metadata in `docs/contracts/events/event-envelope.yaml` and envelope validators.

## Stop Conditions
- Runtime still depends on protobuf-first Kafka assumptions not yet isolated.
- Governance wording remains ambiguous after updates.
