# common-proto

Holds the versioned Protobuf definitions for approved internal gRPC contracts plus legacy compatibility artifacts retained during the Kafka JSON-contract migration.

Kafka event contracts are no longer governed here. The canonical Kafka contract source is [`docs/contracts/events/`](../docs/contracts/events).

Schemas under `src/main/proto` are generated into language-specific stubs by the build (`protobuf-maven-plugin`).

Structure:
- `common/` -> shared protobuf value types still needed by gRPC surfaces.
- `services/` -> approved gRPC service contracts. The currently approved synchronous surface is the wagering gRPC server.

Notes:
- Legacy Kafka event protobuf artifacts have been retired from this module.
- New Kafka event contracts must be defined under `docs/contracts/events/` and must not be added to `common-proto`.

See [`docs/schemas/grpc/README.md`](../docs/schemas/grpc/README.md) for guidance on versioning, ownership, and how these contracts relate to the overall architecture.
