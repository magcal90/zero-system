# 014 gRPC Proto Isolation

Status: Completed on 2026-03-13

## Goal
Separate approved gRPC protobuf usage from Kafka contract legacy.

## Scope
- Inventory the remaining approved gRPC APIs.
- Isolate protobuf modules/files that are still required for those APIs.
- Remove ambiguous positioning that treats one proto set as governing both Kafka and gRPC.

## Out of Scope
- Deleting all protobuf usage from the repo.
- Removing the approved wagering gRPC surface in this slice.

## Planned Work
1. Inventory current gRPC servers, clients, and generated contract dependencies.
2. Decide whether remaining gRPC proto should stay in `common-proto` or move to a narrower module/layout.
3. Update docs to state protobuf is gRPC-only after migration.
4. Remove or mark deprecated any proto artifacts that were Kafka-only.

## Exit Criteria
- Remaining protobuf usage is clearly scoped to approved gRPC surfaces.
- No doc or build configuration implies protobuf is still the Kafka contract source.
- The repo layout makes the gRPC-only nature of protobuf explicit.

## Outcome
- Reframed [`common-proto/README.md`](../common-proto/README.md) and [`common-proto/pom.xml`](../common-proto/pom.xml) so the module is explicitly described as gRPC protobuf plus legacy compatibility, not the Kafka contract authority.
- Updated [`docs/adr/ADR-007-gRPC-Service-Contracts.md`](../docs/adr/ADR-007-gRPC-Service-Contracts.md) to scope `common-proto` to canonical gRPC interfaces only.
- Reworked the schema index and gRPC schema docs:
  - [`docs/schemas/SCHEMAS.md`](../docs/schemas/SCHEMAS.md)
  - [`docs/schemas/grpc/README.md`](../docs/schemas/grpc/README.md)
- Converted the event-schema stubs in [`docs/schemas/events/`](../docs/schemas/events) so they now point at canonical JSON/YAML Kafka contracts first and list protobuf only as legacy compatibility metadata.
- Removed lingering design/ADR wording that still treated `common-proto` as the Kafka source of truth:
  - [`docs/adr/ADR-001-Events-And-Outbox.md`](../docs/adr/ADR-001-Events-And-Outbox.md)
  - [`docs/design/context-map-strategic.md`](../docs/design/context-map-strategic.md)
  - [`docs/design/services/WAGERING-SERVICE.md`](../docs/design/services/WAGERING-SERVICE.md)

## Verification
- `./tools/verify-docs.sh`
- `mvn -pl common-proto -DskipTests compile`

## Residual Risks
- `common-proto/src/main/proto/com/zero/events/**` still physically exists and is still used by compatibility code and tests. This slice isolated the purpose and ownership; it did not remove the legacy event protobuf definitions yet.
