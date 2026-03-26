# Task 114: JSON Kafka Contract Standardization Execution

## Status
Planned.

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

## Stop Conditions
- Runtime still depends on protobuf-first Kafka assumptions not yet isolated.
- Governance wording remains ambiguous after updates.

