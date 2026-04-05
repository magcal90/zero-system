# Module Verification Coverage Map

This map documents `Module Verification` path routing and Maven scopes.

| Path Group | Workflow Job | Maven Scope |
|---|---|---|
| `wagering-service/**` | `verify-wagering` | `mvn -pl wagering-service -am verify -DskipITs` |
| `wallet-service/**` | `verify-wallet` | `mvn -pl wallet-service -am verify -DskipITs` |
| `pool-service/**` | `verify-pool` | `mvn -pl pool-service -am verify -DskipITs` |
| `settlement-service/**`, `dividend-service/**` | `verify-settlement` | `mvn -pl settlement-service,dividend-service -am verify -DskipITs` |
| `event-service/**`, `notification-service/**` | `verify-event` | `mvn -pl event-service,notification-service -am verify -DskipITs` |
| `event-info-service/**` | `verify-event-info` | `mvn -pl event-info-service -am verify -DskipITs` |
| `orchestrator-service/**` | `verify-orchestrator` | `mvn -pl orchestrator-service -am verify -DskipITs` |
| `sale-terminal-service/**`, `online-sale-service/**` | `verify-flat-services` | `mvn -pl sale-terminal-service,online-sale-service -am test-compile -DskipTests` |
| `common/**`, `common-proto/**`, `contracts/**`, `docs/contracts/**` | `verify-infra` | `mvn -pl infrastructure,platform,common,common-proto -am test-compile -DskipTests` |
| `infrastructure/**`, `platform/**`, `tests/**`, `scripts/**`, `docker-compose*.yml`, `.github/workflows/**`, `pom.xml`, `**/pom.xml` | `verify-infra` | `mvn -pl infrastructure,platform,common,common-proto -am test-compile -DskipTests` |

## Notes
- A routing decision artifact is uploaded by `routing-summary` as `module-verification-routing-<run_id>`.
- `docs/**` is detected and reported for visibility in routing summary, but docs-only changes should avoid broad service verification fan-out.
