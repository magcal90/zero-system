# Zero System Artifact Status Map

Updated 2026-03-15 — snapshot refreshed against current code/runtime wiring (Debezium outbox connectors, canonical Kafka topics, and generated architecture maps).

## Legend
- `GREEN` – documented and aligned with the latest implementation.
- `AMBER` – partially covered or requires validation before coding continues.
- `RED` – material gaps; unblock before cutting code.

## Snapshot
| Artifact | Primary Owner | Key Sources | Status | Highlights |
|----------|---------------|-------------|--------|------------|
| ADRs | SAA | `docs/adr/ADR-index.md` | GREEN | ADR catalog is complete and still aligned with module/runtime structure; ADR-003 remains proposed but referenced by settlement behavior. |
| Service specs | SDA | `docs/design/services/*.md` | AMBER | `WAGERING-SERVICE.md` and `SETTLEMENT-DESIGN.md` are present; other service design briefs are still missing or partial. |
| Use cases | DEA | `docs/design/domain/usecases/*.md` | GREEN | Core horse-racing MVP use cases remain covered and match implemented place-bet/dividend/settlement flow. |
| YAML schemas | DSA | `docs/schemas/**`, `docs/schemas/SCHEMAS.md` | AMBER | Schemas exist, and payload validation is type-dispatchable, but full schema-registry enforcement is still not active in consumers. |
| PlantUML diagrams | SAA / EWA | `docs/design/diagrams/**`, `docs/generated/*.puml` | GREEN | Existing architecture/event diagrams plus generated module/context/container/sequence views now reflect current code paths. |
| Service implementation | SDA | `wagering-service`, `wallet-service`, `pool-service`, `dividend-service`, `settlement-service`, `event-service` | GREEN | MVP core services have active domain + messaging + outbox flows with Debezium connector manifests in place. |
| Kafka topics/contracts | EWA | `common/.../KafkaTopics.java`, `docs/contracts/events/**` | AMBER | Most consumers/producers use `KafkaTopics`; notable exception remains pool bet-cancel path (`bet.cancelled`) plus mixed legacy event-type aliases. |
| CDC Outbox / Debezium | EWA / DOA | `infra/debezium/connectors/manifest.yaml`, `infra/debezium/connectors/*.json` | GREEN | Active local runtime connectors: event, wagering, pool, dividend, settlement, wallet; notification connector is implemented but not active in local compose. |
| Domain models | DEA | `common/common-domain`, service domain modules | AMBER | Canonical models are centralized, but service-local duplicates/adapters still exist for some bounded contexts. |
| Workflow orchestration | EWA | `orchestrator-service/**`, `docs/design/events/flows/**` | AMBER | Roll-bet start listener and workflow publisher exist, but leg-settled event ingestion and full end-to-end trigger wiring remain incomplete. |

## Service Delivery Tracker
| Service | Domain | Status | Missing | Blockers | Tests | Last Checked |
|---------|--------|--------|---------|----------|-------|--------------|
| Wagering Service | Bet, Ticket, Saga | 80% | Stricter schema policy + operational hardening (rate limits, replay guardrails) | None for MVP core path | Unit + integration coverage on place-bet and refund flows | 2026-03-15 |
| Wallet Service | Ledger, Transactions | 80% | Broader command/API coverage and stronger operational reconciliation dashboards | None for MVP core path | Unit + messaging + integration tests present | 2026-03-15 |
| Bet Pool Service | Pool, Odds | 75% | Remove remaining literal `bet.cancelled` topic path; projection/perf hardening | Topic normalization for cancellation flow | Domain/application/messaging tests; load benchmark available | 2026-03-15 |
| Dividend Service | Dividend calc | 70% | Expanded edge-case coverage (corrections/revisions) and operational reports | Depends on finalized correction workflow | Domain + messaging tests; needs more scenario breadth | 2026-03-15 |
| Settlement Service | Settlement, Wallet payout | 75% | Expanded rectification + reconciliation automation and negative-path coverage | Depends on correction/leg-settled rollout | Domain + messaging + outbox tests | 2026-03-15 |
| Event Service | Races, Meetings | 75% | Service doc depth + broader lifecycle API hardening | None for MVP core path | Domain/controller + messaging publisher tests | 2026-03-15 |
| Event Info Service | Projections, Query | 55% | Query/API expansion (GraphQL/SSE) and richer projection ops | Depends on broader event coverage | Messaging + controller tests; limited query surface | 2026-03-15 |
| Notification Service | Alerts, Channels | 55% | Runtime activation in compose + channel integration hardening | Not active in local MVP compose runtime | Listener/publisher tests exist, channel adapters still light | 2026-03-15 |
| Workflow Orchestrator | Roll bets, workflows | 45% | Wire real roll-bet producers + leg-settled ingestion; evaluate outbox adoption for publisher | Missing end-to-end event wiring from wagering/settlement | Domain + listener + controller tests | 2026-03-15 |

Update tracker rows whenever a service crosses a milestone so the snapshot stays trustworthy.

---

### ADRs — GREEN (Owner: SAA)
- `docs/adr/ADR-index.md` lists ADR-000 through ADR-017 plus ADR-004b; ADR-003 remains "Proposed" but matches the implemented settlement math.
- Action: keep ADR-003 in review queue and add entries when proto/schema governance decisions solidify.

### Service Specs — AMBER (Owner: SDA)
- Only `docs/design/services/WAGERING-SERVICE.md` and `docs/design/services/SETTLEMENT-DESIGN.md` exist; wallet, pool, event, event-info, notification, orchestrator, and sale terminal lack matching briefs even though code exists (`wallet-service`, `pool-service`, etc.).
- Action: author the missing service specs using the wagering template before expanding APIs.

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
- Wire Kafka listeners for `PoolSnapshotData` and `RaceResultPublishedData`, persist snapshots via `dividend-dataaccess`, and emit `DividendDeclaredData` through the gateway.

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
