# Event Schema Index

This catalog tracks schema/document sources across Kafka contracts and gRPC protobufs.

Kafka contract source of truth:
- [`docs/contracts/events/event-catalog.yaml`](../contracts/events/event-catalog.yaml)
- [`docs/contracts/events/event-envelope.yaml`](../contracts/events/event-envelope.yaml)

Protobuf source of truth for approved gRPC APIs:
- [`common-proto/src/main/proto/com/zero/services/v1/`](../../common-proto/src/main/proto/com/zero/services/v1)
- [`docs/schemas/grpc/README.md`](grpc/README.md)

Legacy event protobufs may still exist under `common-proto/src/main/proto/com/zero/events/`, but they are compatibility artifacts only.
