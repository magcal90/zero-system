# 012 JSON Contract Completion

## Status
Completed on 2026-03-13.

## Goal
Complete the Kafka contract documentation so `docs/contracts/events/` stands on its own without protobuf metadata.

## Scope
- Add or expand per-event YAML contract files under `docs/contracts/events/`.
- Define the full governed JSON envelope shape once and reference it consistently.
- Reduce `event-catalog.yaml` to JSON-contract metadata only.

## Out of Scope
- Removing protobuf from code in this slice.
- Runtime changes outside contract documentation and governance.

## Source Of Truth
1. `docs/contracts/events/event-catalog.yaml`
2. `docs/contracts/events/event-envelope.yaml`
3. `docs/contracts/events/EVENT-GOVERNANCE.md`
4. `docs/contracts/events/README.md`
5. `docs/adr/ADR-021-json-kafka-event-contracts.md`

## Deliverables
- Add missing per-event YAML contract files for all active Kafka events
- Introduce a canonical shared JSON envelope contract
- Reduce `event-catalog.yaml` to JSON-contract metadata only
- Update contract verification/docs to validate YAML contracts instead of proto references

## Outcome
- Added `docs/contracts/events/event-envelope.yaml` as the canonical shared Kafka envelope contract.
- Added the missing per-event YAML contracts for the active catalog entries, including race, wagering, pool, settlement, wallet, and roll-bet events.
- `docs/contracts/events/event-catalog.yaml` now references `contractFile` entries instead of `protoPath`/`protoMessage`.
- Updated contract governance, contract docs, and contract-test coverage to enforce YAML-backed JSON contracts rather than protobuf-backed Kafka contracts.

## Verification
- `tools/verify-docs.sh`
- `mvn -pl tests/contract-tests test`

Latest recorded result on 2026-03-13:
- `tools/verify-docs.sh` passed with 0 warning(s)
- `mvn -pl tests/contract-tests test` passed with 25 tests, 0 failures, 0 errors

## Stop Conditions
- Contract verifier or contract tests still require protobuf metadata in the event catalog
- Missing or ambiguous payload fields that cannot be derived from current domain events
- Approval-required action
- Unrepairable documentation verification failure

## Residual Risks
- Existing code/tests outside the contract-test module still retain protobuf compatibility paths and assumptions; those remain for later slices.
- Some older design/data docs still discuss protobuf/schema-registry Kafka governance and need follow-up cleanup in later tasks.
- The runtime has not been revalidated in this slice because the work was limited to contract documentation and contract-test governance.
