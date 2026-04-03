# Module Inventory Baseline (SB4-001)
Date: 2026-03-28

## Repository Shape
- Root reactor: `com.zero:zero-system` (`packaging=pom`)
- Root first-level modules (16):
  - `common-proto`, `common`
  - `wagering-service`, `pool-service`, `dividend-service`, `settlement-service`, `wallet-service`, `event-service`, `event-info-service`, `orchestrator-service`, `notification-service`
  - `sale-terminal-service`, `online-sale-service`
  - `infrastructure`, `docs`, `tests`

## Service/Module Inventory
| Service | Pattern | Modules |
|---|---|---|
| `wagering-service` | layered (multi-module) | `wagering-api`, `wagering-domain` -> (`wagering-usecase`, `wagering-domain-core`), `wagering-persistence-adapter`, `wagering-messaging-adapter` |
| `pool-service` | layered (multi-module + utility) | `pool-api`, `pool-domain` -> (`pool-usecase`, `pool-domain-core`), `pool-persistence-adapter`, `pool-messaging-adapter`, `pool-load` |
| `dividend-service` | layered (multi-module) | `dividend-api`, `dividend-domain` -> (`dividend-usecase`, `dividend-domain-core`), `dividend-persistence-adapter`, `dividend-messaging-adapter` |
| `settlement-service` | layered (multi-module) | `settlement-api`, `settlement-domain` -> (`settlement-usecase`, `settlement-domain-core`), `settlement-persistence-adapter`, `settlement-messaging-adapter` |
| `wallet-service` | layered (multi-module) | `wallet-api`, `wallet-domain` -> (`wallet-usecase`, `wallet-domain-core`), `wallet-persistence-adapter`, `wallet-messaging-adapter` |
| `event-service` | layered (multi-module) | `event-api`, `event-domain` -> (`event-usecase`, `event-domain-core`), `event-persistence-adapter`, `event-messaging-adapter` |
| `event-info-service` | layered (multi-module) | `event-info-api`, `event-info-domain` -> (`event-info-usecase`, `event-info-domain-core`), `event-info-persistence-adapter`, `event-info-messaging-adapter` |
| `orchestrator-service` | layered (multi-module) | `orchestrator-api`, `orchestrator-domain` -> (`orchestrator-usecase`, `orchestrator-domain-core`), `orchestrator-persistence-adapter`, `orchestrator-messaging-adapter` |
| `notification-service` | layered (multi-module) | `notification-api`, `notification-domain` -> (`notification-usecase`, `notification-domain-core`), `notification-persistence-adapter`, `notification-messaging-adapter` |
| `sale-terminal-service` | flat/single-module | `sale-terminal-service` only (`jar`) |
| `online-sale-service` | flat/single-module | `online-sale-service` only (`jar`) |

## Spring Boot Entrypoints
`@SpringBootApplication` entrypoints found in 9 application modules:
- `dividend-api`
- `event-api`
- `event-info-api`
- `notification-api`
- `orchestrator-api`
- `pool-api`
- `settlement-api`
- `wagering-api`
- `wallet-api`

No Spring Boot entrypoint detected in:
- `sale-terminal-service`
- `online-sale-service`

## Shared Foundations
- Common: `common/common-domain`, `common/common-api`, `common/common-persistence-adapter`, `common-proto`
- Infrastructure: `infrastructure/kafka/*`, `infrastructure/outbox-framework`, `infrastructure/saga-framework`, `infrastructure/file-processing`, `infrastructure/notification`, `infrastructure/web-publisher`, `infrastructure/data-sync`, `infrastructure/logging-monitoring`
- Tests: `tests/unit-tests`, `tests/integration-tests`, `tests/contract-tests`

## Baseline Notes
- Service structure is mostly layered and consistent.
- Two services are currently flat placeholders: `sale-terminal-service`, `online-sale-service`.
- `spring-boot.repackage.skip=true` is configured at root and applies broadly unless overridden.

## Failure Attribution
- Pre-existing failures/issues observed: none during inventory capture.
- Issues caused by SB4-001 work: none.
