# Zero System Artifact Status Map

Updated 2026-03-27 — snapshot refreshed after MVP2.1 hardening/status reconciliation (runtime proofs, readiness gates, and task closeout updates).

## Legend
- `GREEN` – documented and aligned with the latest implementation.
- `AMBER` – partially covered or requires validation before coding continues.
- `RED` – material gaps; unblock before cutting code.

## Snapshot
| Artifact | Primary Owner | Key Sources | Status | Highlights |
|----------|---------------|-------------|--------|------------|
| ADRs | SAA | `docs/adr/ADR-index.md` | GREEN | ADR catalog is complete and still aligned with module/runtime structure; ADR-003 remains proposed but referenced by settlement behavior. |
| Service specs | SDA | `docs/design/services/*.md` | GREEN | Design-layer briefs now cover wagering, settlement, wallet, pool, event, event-info, notification, and orchestrator services. |
| Use cases | DEA | `docs/design/domain/usecases/*.md` | GREEN | Core horse-racing MVP use cases remain covered and match implemented place-bet/dividend/settlement flow. |
| YAML schemas | DSA | `docs/schemas/**`, `docs/schemas/SCHEMAS.md` | AMBER | Schemas exist, and payload validation is type-dispatchable, but full schema-registry enforcement is still not active in consumers. |
| PlantUML diagrams | SAA / EWA | `docs/design/diagrams/**`, `docs/generated/*.puml` | GREEN | Existing architecture/event diagrams plus generated module/context/container/sequence views now reflect current code paths. |
| Service implementation | SDA | `wagering-service`, `wallet-service`, `pool-service`, `dividend-service`, `settlement-service`, `event-service` | GREEN | MVP core services have active domain + messaging + outbox flows with Debezium connector manifests in place. |
| Kafka topics/contracts | EWA | `common/.../KafkaTopics.java`, `docs/contracts/events/**` | AMBER | Most consumers/producers use `KafkaTopics`; notable exception remains pool bet-cancel path (`bet.cancelled`) plus mixed legacy event-type aliases. |
| CDC Outbox / Debezium | EWA / DOA | `ops/debezium/connectors/manifest.yaml`, `ops/debezium/connectors/*.json` | GREEN | Active local runtime connectors include event, wagering, pool, dividend, settlement, wallet, and notification in bounded compose proofs. |
| Domain models | DEA | `common/common-domain`, service domain modules | AMBER | Canonical models are centralized, but service-local duplicates/adapters still exist for some bounded contexts. |
| Workflow orchestration | EWA | `orchestrator-service/**`, `docs/design/events/flows/**` | GREEN | Roll-bet runtime/recovery hardening slices are implemented with readiness-gate evidence; continue monitoring residual event-info completeness separately. |

## Service Delivery Tracker
| Service | Domain | Status | Missing | Blockers | Tests | Last Checked |
|---------|--------|--------|---------|----------|-------|--------------|
| Wagering Service | Bet, Ticket, Saga | 90% | Continued schema-governance hardening and optional API ergonomics | None for MVP core path | Unit + integration coverage on place-bet and refund flows | 2026-03-27 |
| Wallet Service | Ledger, Transactions | 90% | Additional admin/query APIs and dashboards | None for MVP core path | Unit + messaging + integration tests present | 2026-03-27 |
| Bet Pool Service | Pool, Odds | 88% | Remaining projection/perf optimization backlog | None blocking MVP2.1 readiness | Domain/application/messaging tests; load benchmark available | 2026-03-27 |
| Dividend Service | Dividend calc | 86% | Extra correction/revision scenario depth | None blocking MVP2.1 readiness | Domain + messaging tests with runtime proof coverage | 2026-03-27 |
| Settlement Service | Settlement, Wallet payout | 88% | Extended negative-path and audit query surfaces | None for MVP core path | Domain + messaging + outbox tests | 2026-03-27 |
| Event Service | Races, Meetings | 88% | Optional lifecycle API depth and runbook polish | None for MVP core path | Domain/controller + messaging publisher tests | 2026-03-27 |
| Event Info Service | Projections, Query | 70% | Projection completeness and richer query surface (Task 096) | Event-info completeness remains open | Messaging + controller tests; runtime checks in place | 2026-03-27 |
| Notification Service | Alerts, Channels | 80% | Channel integration hardening and retry policy tuning | No runtime-activation blocker | Listener/publisher tests + runtime proof script | 2026-03-27 |
| Workflow Orchestrator | Roll bets, workflows | 84% | Additional observability and policy drift guard refinements | No core-path blocker | Domain + listener + controller tests + runtime/recovery proofs | 2026-03-27 |

Update tracker rows whenever a service crosses a milestone so the snapshot stays trustworthy.

---

### ADRs — GREEN (Owner: SAA)
- `docs/adr/ADR-index.md` lists ADR-000 through ADR-017 plus ADR-004b; ADR-003 remains "Proposed" but matches the implemented settlement math.
- Action: keep ADR-003 in review queue and add entries when proto/schema governance decisions solidify.

### Service Specs — GREEN (Owner: SDA)
- `docs/design/services/` now includes design-layer briefs for wallet, pool, event, event-info, notification, and orchestrator in addition to wagering and settlement.
- Action: keep these briefs synchronized with OpenAPI/event contract changes in the same PR.

### Use Cases — GREEN (Owner: DEA)
- `docs/design/domain/usecases/` contains UC-001…UC-008, pool lifecycle, and new settlement/event-info use cases; they align with the PlaceBet → Dividend path.
- Action: keep these docs synchronized with workflow updates (e.g., roll-bet variants once orchestrator matures).

### YAML Schemas — AMBER (Owner: DSA)
- Schemas for wallets, bets, races, dividends, and settlements live under `docs/schemas/**` and are cataloged in `SCHEMAS.md`.
- Action: wire the schema files into `PayloadValidator`/Schema Registry so consumers stop accepting arbitrary JSON.

### PlantUML Diagrams — GREEN (Owner: SAA/EWA)
- Architecture, event flows, and saga diagrams under `docs/design/diagrams/**` mirror ADR decisions and mention the active services.
- Action: refresh renders once new service specs (wallet, pool, event info, notification) are checked in.

### Codex-Generated Java — AMBER (Owner: SDA)
- Wallet, wagering, pool, settlement, event, event-info, notification, and orchestrator services all have domain/application/adapters, but several rely on auto-DDL, manual Kafka topics, or missing APIs.
- Action: follow the Implementation Checklist to add migrations, canonical Kafka usage, and integration tests.

### Kafka Topics — AMBER (Owner: EWA)
- `KafkaTopics` enumerates canonical names, yet multiple code paths use literals: `PoolRegistrationConsumer`'s BetCancelled listener, `KafkaNotificationListener`, and all orchestrator listeners/publishers.
- Action: refactor those consumers/publishers to use the shared constants + envelope classes and document DLQ mappings per ADR-010.

### Domain Models — AMBER (Owner: DEA)
- Canonical value objects live in `common/common-domain`, but wallet/pool aggregates are redefined in service modules.
- Action: converge on single-source aggregates and publish mapping docs/diagrams so services don’t fork core models.

### Workflow Specs — GREEN (Owner: EWA)
- PlaceBet saga, workflow overview, and settlement flows in `docs/design/events/sagas/` + `docs/design/events/flows/` reflect ADR-004/ADR-010.
- Action: extend saga docs once roll-bet continuation + notification flows are implemented.

---

## Codex Micro-Commit Tasks
Use these to seed focused Codex sessions.

### Shared Foundation
- Implement JSON schema + protobuf validation inside `PayloadValidator` and populate `common-proto/src/main/proto` with wallet/wagering/pool/dividend/event definitions.

### Wallet Service
- Add POST `/api/v1/wallets/{id}/debit|credit|refund` + gRPC commands that delegate to `WalletApplicationService`, then cover them with controller + Kafka integration tests.

### Wagering Service
- Introduce an outbox-backed `WageringEventGateway` and persist idempotency reservations so PlaceBet requests survive restarts.

### Pool Service
- Replace literal Kafka topics in `PoolRegistrationConsumer`/`BetCancelledConsumer`, add schema references, and create Flyway migrations for pool tables.

### Dividend Service
- Wire Kafka listeners for `PoolSnapshotData` and `RaceResultPublishedData`, persist snapshots via `dividend-persistence-adapter`, and emit `DividendDeclaredData` through the gateway.

### Settlement Service
- Connect `DividendDeclaredConsumer` → `SettlementProcessingService` → wallet instruction gateway with canonical topics + DLQ handling and add integration tests.

### Event Service
- Back `KafkaRaceEventPublisher` with the shared outbox and document the service in `docs/design/services/EVENT-SERVICE.md` before exposing webhooks.

### Event Info Service
- Move `KafkaEventInfoListener` to the shared `EventEnvelope` + schema validation and add the GraphQL API described in UC-006.

### Notification Service
- Convert `KafkaNotificationListener` to canonical topics/envelopes and externalize channel templates + secrets (Vault) before enabling retries.

### Workflow Orchestrator
- Replace the bespoke JSON envelope with `com.zero.common.domain.events.EventEnvelope`, adopt `KafkaTopics.ORCHESTRATOR_EVENTS`, and emit roll-bet continuation events via the outbox.
