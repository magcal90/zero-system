# gRPC / Protobuf Schemas

The authoritative `.proto` files for approved gRPC APIs live in the build module `common-proto/src/main/proto`.
This folder remains for documentation purposes. Consult the module for the latest protobuf contracts and use this README for architectural guidance.

Kafka contracts are not governed here. Canonical Kafka event contracts live under [`docs/contracts/events/`](../../contracts/events/).

## Versioning & Packages
- Each contract uses a versioned package under `com.zero.*.v1` (for example `com.zero.events.wallet.v1`, `com.zero.services.v1`).
- Shared types are defined in `common.proto` and `selection.proto` within the module.
- Imports leverage Google well-known types (`google.protobuf.Timestamp`, `google.type.Money`).

## Proto Files (see `common-proto/src/main/proto`)
- `common/` – Shared identifiers (`common.proto`) and selections (`selection.proto`).
- `services/` – Internal RPC contracts (`wagering.proto`, `wallet.proto`, `pool.proto`, `settlement.proto`, etc.). Only wagering gRPC is currently approved for active use.
- `events/` – Legacy protobuf compatibility artifacts retained during the Kafka JSON-contract migration. They are not the source of truth for Kafka topics.

## Conventions
- Generated stubs should live in dedicated build modules (e.g., `common-proto`), not under `docs/`.
- Changes to active gRPC `.proto` files require regenerating stubs and running compatibility checks (e.g., Buf, Protodoc).
- Align enums with REST schemas (e.g., `channelCodes.yaml`) to keep edge APIs & gRPC contracts consistent.
