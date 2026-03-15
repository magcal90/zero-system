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
  - submodules: `common-application`, `common-dataaccess`, `common-domain`
- `common-proto`
  - protobuf contracts and generated model module consumed by services (notably `wagering-application`)
- `infrastructure`
  - submodules: `kafka`, `outbox-framework`, `saga-framework`, `file-processing`, `notification`, `web-publisher`, `data-sync`, `logging-monitoring`
  - `kafka` further splits into `kafka-config-data`, `kafka-model`, `kafka-producer`, `kafka-consumer`

### Business services

- `wagering-service`
  - submodules: `wagering-domain` (`wagering-domain-core`, `wagering-application-service`), `wagering-dataaccess`, `wagering-messaging`, `wagering-application`
  - direct internal deps (inferred from poms):
    - `wagering-application` -> `wagering-application-service`, `wagering-domain-core`, `wagering-dataaccess`, `wagering-messaging`, `common-application`, `common-domain`, `common-proto`
    - `wagering-application-service` -> `wallet-application-service` (cross-service compile-time dependency)
    - `wagering-messaging` -> `kafka-consumer`, `kafka-producer`, `outbox-framework`, `common-application`

- `pool-service`
  - submodules: `pool-domain` (`pool-domain-core`, `pool-application-service`), `pool-dataaccess`, `pool-messaging`, `pool-application`, `pool-load`
  - direct internal deps:
    - `pool-application` -> `pool-application-service`, `pool-domain-core`, `pool-dataaccess`, `pool-messaging`
    - `pool-messaging` -> `outbox-framework`, `common-application`, `common-domain`

- `dividend-service`
  - submodules: `dividend-domain` (`dividend-domain-core`, `dividend-application-service`), `dividend-dataaccess`, `dividend-messaging`, `dividend-application`
  - direct internal deps:
    - `dividend-application` -> `dividend-application-service`, `dividend-domain-core`, `dividend-dataaccess`, `dividend-messaging`
    - `dividend-messaging` -> `outbox-framework`, `common-application`, `common-dataaccess`

- `settlement-service`
  - submodules: `settlement-domain` (`settlement-domain-core`, `settlement-application-service`), `settlement-dataaccess`, `settlement-messaging`, `settlement-application`
  - direct internal deps:
    - `settlement-application` -> `settlement-application-service`, `settlement-domain-core`, `settlement-dataaccess`, `settlement-messaging`
    - `settlement-messaging` -> `common-application` (and settlement internal modules)

- `wallet-service`
  - submodules: `wallet-domain` (`wallet-domain-core`, `wallet-application-service`), `wallet-dataaccess`, `wallet-messaging`, `wallet-application`
  - direct internal deps:
    - `wallet-application` -> `wallet-application-service`, `wallet-domain-core`, `wallet-dataaccess`, `wallet-messaging`
    - `wallet-messaging` -> `kafka-consumer`, `kafka-producer`, `common-application`, `common-dataaccess`, `common-domain`

- `event-service`
  - submodules: `event-domain` (`event-domain-core`, `event-application-service`), `event-dataaccess`, `event-messaging`, `event-application`
  - direct internal deps:
    - `event-application` -> `event-application-service`, `event-domain-core`, `event-dataaccess`, `event-messaging`
    - `event-messaging` -> `outbox-framework`, `common-application`

- `event-info-service`
  - submodules: `event-info-domain` (`event-info-domain-core`, `event-info-application-service`), `event-info-dataaccess`, `event-info-messaging`, `event-info-application`
  - direct internal deps:
    - `event-info-application` -> `event-info-application-service`, `event-info-domain-core`, `event-info-dataaccess`, `event-info-messaging`
    - `event-info-messaging` -> `common-application`, `common-domain`

- `orchestrator-service`
  - submodules: `orchestrator-domain` (`orchestrator-domain-core`, `orchestrator-application-service`), `orchestrator-dataaccess`, `orchestrator-messaging`, `orchestrator-application`
  - direct internal deps:
    - `orchestrator-application` -> `orchestrator-application-service`, `orchestrator-domain-core`, `orchestrator-dataaccess`, `orchestrator-messaging`, `common-domain`
    - `orchestrator-messaging` -> `common-application`, `common-domain`

- `notification-service`
  - submodules: `notification-domain` (`notification-domain-core`, `notification-application-service`), `notification-dataaccess`, `notification-messaging`, `notification-application`
  - direct internal deps:
    - `notification-application` -> `notification-application-service`, `notification-domain-core`, `notification-dataaccess`, `notification-messaging`
    - `notification-messaging` -> `outbox-framework`, `common-application`, `common-domain`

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
- `event-info-service`, `orchestrator-service`, `notification-service`, `sale-terminal-service`, `online-sale-service` have application configs but are not currently wired into the root compose runtime.

## 4) Inferred Dependency Graph (Service-Level)

Build-time/common dependency baseline:
- Most services depend on `common-domain` and/or `common-application`.
- Messaging modules commonly depend on `outbox-framework` and Kafka infra modules.

Cross-service coupling observed in Maven dependencies:
- `wagering-application-service` -> `wallet-application-service`
  - This is a direct compile-time edge from wagering to wallet domain-application API.

Runtime infrastructure dependency baseline:
- Service -> Postgres (service-owned DB)
- Service -> Kafka (event transport)
- Connect -> Postgres + Kafka (CDC pipeline runtime)

## 5) Notes and Risks

- This map is inferred statically from module declarations and config; it does not guarantee all edges are exercised at runtime.
- `sale-terminal-service` and `online-sale-service` currently look like placeholders from both package and runtime configuration perspective.
- Root compose currently demonstrates MVP-centric runtime (6 business services + infra), not full module activation.
