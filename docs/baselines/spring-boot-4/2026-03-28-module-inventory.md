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
| `wagering-service` | layered (multi-module) | `wagering-application`, `wagering-domain` -> (`wagering-application-service`, `wagering-domain-core`), `wagering-dataaccess`, `wagering-messaging` |
| `pool-service` | layered (multi-module + utility) | `pool-application`, `pool-domain` -> (`pool-application-service`, `pool-domain-core`), `pool-dataaccess`, `pool-messaging`, `pool-load` |
| `dividend-service` | layered (multi-module) | `dividend-application`, `dividend-domain` -> (`dividend-application-service`, `dividend-domain-core`), `dividend-dataaccess`, `dividend-messaging` |
| `settlement-service` | layered (multi-module) | `settlement-application`, `settlement-domain` -> (`settlement-application-service`, `settlement-domain-core`), `settlement-dataaccess`, `settlement-messaging` |
| `wallet-service` | layered (multi-module) | `wallet-application`, `wallet-domain` -> (`wallet-application-service`, `wallet-domain-core`), `wallet-dataaccess`, `wallet-messaging` |
| `event-service` | layered (multi-module) | `event-application`, `event-domain` -> (`event-application-service`, `event-domain-core`), `event-dataaccess`, `event-messaging` |
| `event-info-service` | layered (multi-module) | `event-info-application`, `event-info-domain` -> (`event-info-application-service`, `event-info-domain-core`), `event-info-dataaccess`, `event-info-messaging` |
| `orchestrator-service` | layered (multi-module) | `orchestrator-application`, `orchestrator-domain` -> (`orchestrator-application-service`, `orchestrator-domain-core`), `orchestrator-dataaccess`, `orchestrator-messaging` |
| `notification-service` | layered (multi-module) | `notification-application`, `notification-domain` -> (`notification-application-service`, `notification-domain-core`), `notification-dataaccess`, `notification-messaging` |
| `sale-terminal-service` | flat/single-module | `sale-terminal-service` only (`jar`) |
| `online-sale-service` | flat/single-module | `online-sale-service` only (`jar`) |

## Spring Boot Entrypoints
`@SpringBootApplication` entrypoints found in 9 application modules:
- `dividend-application`
- `event-application`
- `event-info-application`
- `notification-application`
- `orchestrator-application`
- `pool-application`
- `settlement-application`
- `wagering-application`
- `wallet-application`

No Spring Boot entrypoint detected in:
- `sale-terminal-service`
- `online-sale-service`

## Shared Foundations
- Common: `common/common-domain`, `common/common-application`, `common/common-dataaccess`, `common-proto`
- Infrastructure: `infrastructure/kafka/*`, `infrastructure/outbox-framework`, `infrastructure/saga-framework`, `infrastructure/file-processing`, `infrastructure/notification`, `infrastructure/web-publisher`, `infrastructure/data-sync`, `infrastructure/logging-monitoring`
- Tests: `tests/unit-tests`, `tests/integration-tests`, `tests/contract-tests`

## Baseline Notes
- Service structure is mostly layered and consistent.
- Two services are currently flat placeholders: `sale-terminal-service`, `online-sale-service`.
- `spring-boot.repackage.skip=true` is configured at root and applies broadly unless overridden.

## Failure Attribution
- Pre-existing failures/issues observed: none during inventory capture.
- Issues caused by SB4-001 work: none.
