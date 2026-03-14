# 013 Kafka Test And Tooling Migration

Status: Completed on 2026-03-13

## Goal
Remove protobuf-first assumptions from Kafka-side tests, validation, and tooling.

## Scope
- Replace protobuf Kafka fixtures with JSON envelope fixtures.
- Update validation and generator tooling to consume the JSON/YAML contract set.
- Retire Kafka-side protobuf contract checks where they are no longer authoritative.

## Out of Scope
- Removing approved gRPC protobuf usage.
- Full runtime code cleanup beyond tests/tooling.

## Planned Work
1. Inventory Kafka-side tests and tooling that still rely on `common-proto`.
2. Replace protobuf fixtures with JSON contract fixtures.
3. Update validation/generation scripts to read `docs/contracts/events/`.
4. Remove obsolete Kafka protobuf validation steps from docs and CI guidance.

## Exit Criteria
- Kafka contract tests pass without `common-proto` as the source of truth.
- Tooling reads JSON/YAML contract docs directly.
- Remaining protobuf usage is limited to approved gRPC areas or tracked debt.

## Outcome
- Removed stale proto-based Kafka contract helper methods and unused allow-list resources from the contract test support layer.
- Renamed the remaining contract coverage test to YAML/JSON terminology so the test suite no longer presents protobuf as the Kafka source of truth.
- Rewrote Kafka schema/tooling guidance in [`docs/design/data/schema-registry-integration.md`](../docs/design/data/schema-registry-integration.md), [`docs/design/data/kafka-topics-schema.md`](../docs/design/data/kafka-topics-schema.md), and [`docs/design/data/KAFKA-TOPICS-COMBINED.md`](../docs/design/data/KAFKA-TOPICS-COMBINED.md) to point at `docs/contracts/events/` rather than `common-proto`.
- Updated [`tools/codex-docs-stabilize.sh`](../tools/codex-docs-stabilize.sh) so its doc-repair prompts now assume JSON-first Kafka contracts instead of proto-first governance.

## Verification
- `./tools/verify-docs.sh`
- `mvn -pl tests/contract-tests test`

## Residual Risks
- Runtime modules and unit tests under `common/common-application` still contain protobuf mappers and protobuf-focused tests. Those are deferred to later slices because they are runtime/code migration work, not contract-tooling governance.
