# Task 116: ADR Protobuf/Kafka Wording Cleanup

## Status
Completed on 2026-03-27.

## Goal
Remove remaining ADR wording that can be misread as protobuf-first for Kafka, while preserving approved gRPC protobuf scope.

## Scope
1. Review ADRs with mixed protobuf/Kafka wording (initial targets: `ADR-016`, `ADR-008`).
2. Rewrite ambiguous lines to explicitly separate Kafka JSON contract governance from gRPC protobuf contracts.
3. Keep ADR intent/history intact; only clarify normative wording.

## Source Of Truth
1. `docs/adr/ADR-021-json-kafka-event-contracts.md`
2. `docs/contracts/events/EVENT-GOVERNANCE.md`
3. `docs/adr/ADR-007-gRPC-Service-Contracts.md`
4. `docs/adr/ADR-016-testing-and-certification-framework.md`
5. `docs/adr/ADR-008-Correlation-Tracking.md`

## Deliverables
- Updated ADR wording for Kafka vs gRPC contract boundaries.
- No ADR statement implying protobuf is canonical for Kafka.
- Cross-reference consistency with ADR-021 and event governance docs.

## Verification
- `rg -n "protobuf|Kafka|JSON" docs/adr/ADR-007-gRPC-Service-Contracts.md docs/adr/ADR-008-Correlation-Tracking.md docs/adr/ADR-016-testing-and-certification-framework.md docs/adr/ADR-021-json-kafka-event-contracts.md`
- `tools/verify-docs.sh`

## Stop Conditions
- Clarification requires changing historical ADR decisions beyond wording alignment.
- Conflicting ADR norms cannot be reconciled without a new ADR.

## Delivered
1. Updated `ADR-016` contract-testing and CI gate wording to explicitly separate Kafka JSON contract checks from protobuf checks.
2. Updated `ADR-008` identifier-policy wording to distinguish Kafka JSON contract docs from gRPC protobuf schemas.
3. Preserved original ADR intent while removing protobuf-first ambiguity for Kafka.
