# Repository Module and Service Map

Generated on 2026-03-14 from:
- Maven reactor/module declarations (`pom.xml` files)
- Java package structure (`src/main/java/com/zero/...`)
- Runtime config (`docker-compose.yml`, service `application.yml`)

## 1) Reactor-Level Inventory

Top-level Maven modules:
- `common-proto`
- `common`
- `wagering-service`
- `pool-service`
- `dividend-service`
- `settlement-service`
- `wallet-service`
- `event-service`
- `event-info-service`
- `orchestrator-service`
- `notification-service`
- `sale-terminal-service`
- `online-sale-service`
- `infrastructure`
- `docs`
- `tests`

Monorepo/multi-module shape:
- Domain/service code is split by bounded context (`com.zero.wagering`, `com.zero.pool`, `com.zero.dividend`, `com.zero.settlement`, `com.zero.wallet`, `com.zero.event`, `com.zero.eventinfo`, `com.zero.orchestrator`, `com.zero.notification`).
- Shared libraries are in `common`, `common-proto`, and `infrastructure/*`.
- Test aggregation is in `tests/*`.

## 2) Service Module Inventory (Build-Time)

### Core shared modules

- `common`
  - submodules: `common-api`, `common-persistence-adapter`, `common-domain`
- `common-proto`
  - protobuf contracts and generated model module consumed by services (notably `wagering-api`)
- `infrastructure`
  - submodules: `kafka`, `outbox-framework`, `saga-framework`, `file-processing`, `notification`, `web-publisher`, `data-sync`, `logging-monitoring`
  - `kafka` further splits into `kafka-config-data`, `kafka-model`, `kafka-producer`, `kafka-consumer`

### Business services

- `wagering-service`
  - submodules: `wagering-domain` (`wagering-domain-core`, `wagering-usecase`), `wagering-persistence-adapter`, `wagering-messaging-adapter`, `wagering-api`
  - direct internal deps (inferred from poms):
    - `wagering-api` -> `wagering-usecase`, `wagering-domain-core`, `wagering-persistence-adapter`, `wagering-messaging-adapter`, `common-api`, `common-domain`, `common-proto`
    - `wagering-usecase` -> `wallet-usecase` (cross-service compile-time dependency)
    - `wagering-messaging-adapter` -> `kafka-consumer`, `kafka-producer`, `outbox-framework`, `common-api`

- `pool-service`
  - submodules: `pool-domain` (`pool-domain-core`, `pool-usecase`), `pool-persistence-adapter`, `pool-messaging-adapter`, `pool-api`
  - direct internal deps:
    - `pool-api` -> `pool-usecase`, `pool-domain-core`, `pool-persistence-adapter`, `pool-messaging-adapter`
    - `pool-messaging-adapter` -> `outbox-framework`, `common-api`, `common-domain`

- `tests`
  - submodules: `unit-tests`, `integration-tests`, `contract-tests`, `performance/pool-load`

- `dividend-service`
  - submodules: `dividend-domain` (`dividend-domain-core`, `dividend-usecase`), `dividend-persistence-adapter`, `dividend-messaging-adapter`, `dividend-api`
  - direct internal deps:
    - `dividend-api` -> `dividend-usecase`, `dividend-domain-core`, `dividend-persistence-adapter`, `dividend-messaging-adapter`
    - `dividend-messaging-adapter` -> `outbox-framework`, `common-api`, `common-persistence-adapter`

- `settlement-service`
  - submodules: `settlement-domain` (`settlement-domain-core`, `settlement-usecase`), `settlement-persistence-adapter`, `settlement-messaging-adapter`, `settlement-api`
  - direct internal deps:
    - `settlement-api` -> `settlement-usecase`, `settlement-domain-core`, `settlement-persistence-adapter`, `settlement-messaging-adapter`
    - `settlement-messaging-adapter` -> `common-api` (and settlement internal modules)

- `wallet-service`
  - submodules: `wallet-domain` (`wallet-domain-core`, `wallet-usecase`), `wallet-persistence-adapter`, `wallet-messaging-adapter`, `wallet-api`
  - direct internal deps:
    - `wallet-api` -> `wallet-usecase`, `wallet-domain-core`, `wallet-persistence-adapter`, `wallet-messaging-adapter`
    - `wallet-messaging-adapter` -> `kafka-consumer`, `kafka-producer`, `common-api`, `common-persistence-adapter`, `common-domain`

- `event-service`
  - submodules: `event-domain` (`event-domain-core`, `event-usecase`), `event-persistence-adapter`, `event-messaging-adapter`, `event-api`
  - direct internal deps:
    - `event-api` -> `event-usecase`, `event-domain-core`, `event-persistence-adapter`, `event-messaging-adapter`
    - `event-messaging-adapter` -> `outbox-framework`, `common-api`

- `event-info-service`
  - submodules: `event-info-domain` (`event-info-domain-core`, `event-info-usecase`), `event-info-persistence-adapter`, `event-info-messaging-adapter`, `event-info-api`
  - direct internal deps:
    - `event-info-api` -> `event-info-usecase`, `event-info-domain-core`, `event-info-persistence-adapter`, `event-info-messaging-adapter`
    - `event-info-messaging-adapter` -> `common-api`, `common-domain`

- `orchestrator-service`
  - submodules: `orchestrator-domain` (`orchestrator-domain-core`, `orchestrator-usecase`), `orchestrator-persistence-adapter`, `orchestrator-messaging-adapter`, `orchestrator-api`
  - direct internal deps:
    - `orchestrator-api` -> `orchestrator-usecase`, `orchestrator-domain-core`, `orchestrator-persistence-adapter`, `orchestrator-messaging-adapter`, `common-domain`
    - `orchestrator-messaging-adapter` -> `common-api`, `common-domain`

- `notification-service`
  - submodules: `notification-domain` (`notification-domain-core`, `notification-usecase`), `notification-persistence-adapter`, `notification-messaging-adapter`, `notification-api`
  - direct internal deps:
    - `notification-api` -> `notification-usecase`, `notification-domain-core`, `notification-persistence-adapter`, `notification-messaging-adapter`
    - `notification-messaging-adapter` -> `outbox-framework`, `common-api`, `common-domain`

### Other top-level modules

- `sale-terminal-service`
  - single-module shell with minimal runtime config (`spring.application.name` only)
- `online-sale-service`
  - single-module shell with minimal runtime config (`spring.application.name` only)
- `docs`
  - documentation build module
- `tests`
  - `unit-tests`, `integration-tests`, `contract-tests`
  - `unit-tests` depends on multiple domain/infrastructure modules across contexts

## 3) Runtime Inventory and Dependencies

From `docker-compose.yml`, active runtime stack includes:
- Infrastructure: `postgres`, `kafka`, `connect` (Debezium Kafka Connect), `kafka-ui`
- Application services in compose:
  - `wagering-service`
  - `event-service`
  - `pool-service`
  - `dividend-service`
  - `settlement-service`
  - `wallet-service`

All six application containers are configured with:
- dedicated Postgres database URL/credentials
- Kafka bootstrap (`kafka:9092`)
- dependency on healthy `postgres` + `kafka`

Debezium/Kafka Connect runtime:
- `connect` runs `debezium/connect:2.7.3.Final`
- JSON converter is configured (`org.apache.kafka.connect.json.JsonConverter`, schemas disabled)
- runtime implies CDC outbox/event-capture flow is expected where connectors are registered

Observed non-compose application modules:
- `orchestrator-service`, `sale-terminal-service`, and `online-sale-service` have application configs but are not currently wired into the root compose runtime.

## 4) Inferred Dependency Graph (Service-Level)

Build-time/common dependency baseline:
- Most services depend on `common-domain` and/or `common-api`.
- Messaging modules commonly depend on `outbox-framework` and Kafka infra modules.

Cross-service coupling observed in Maven dependencies:
- `wagering-usecase` -> `wallet-usecase`
  - This is a direct compile-time edge from wagering to wallet domain-application API.

Runtime infrastructure dependency baseline:
- Service -> Postgres (service-owned DB)
- Service -> Kafka (event transport)
- Connect -> Postgres + Kafka (CDC pipeline runtime)

## 5) Notes and Risks

- This map is inferred statically from module declarations and config; it does not guarantee all edges are exercised at runtime.
- `sale-terminal-service` and `online-sale-service` currently look like placeholders from both package and runtime configuration perspective.
- Root compose currently demonstrates MVP-centric runtime (6 business services + infra), not full module activation.
