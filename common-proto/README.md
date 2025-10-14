# common-proto

Holds the versioned Protobuf definitions for internal gRPC contracts **and** Kafka event payloads.
Schemas under `src/main/proto` are generated into language-specific stubs by the build
(`protobuf-maven-plugin`).

Structure:
- `common/` → shared enums/value objects consumed by both services and events.
- `services/` → gRPC service contracts (Wallet, Pool, Settlement, Wagering, etc.).
- `events/` → topic-aligned payloads (`race/`, `bet/`, `pool/`, `dividend/`, `settlement/`,
  `wallet/`, `notification/`) that mirror `docs/design/diagrams/data/zero-project-kafka-topics.puml`.

See `docs/schemas/grpc/README.md` for guidance on versioning, ownership, and how these contracts
relate to the overall architecture.
