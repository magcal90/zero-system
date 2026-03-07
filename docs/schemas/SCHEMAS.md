# Event Schema Index

This catalog tracks event contract sources for Kafka payloads.
Canonical source of truth is protobuf under `common-proto/src/main/proto/com/zero/events/`.

- Envelope: [`EventEnvelope.proto`](../../common-proto/src/main/proto/com/zero/events/common/v1/EventEnvelope.proto)
- Metadata: [`EventMetadata.proto`](../../common-proto/src/main/proto/com/zero/events/common/v1/EventMetadata.proto)

Use [`docs/contracts/events/event-catalog.yaml`](../contracts/events/event-catalog.yaml) for active topic-to-message mapping.
