# Zero System Artifact Status Map

Updated 2025-12-09 — ties each major specification and code asset to its owner (see `AGENTS.md`) so everyone can see what is done, amber, or blocked without traversing the tree.

## Legend
- `GREEN` – documented and aligned with the latest implementation.
- `AMBER` – partially covered or requires validation before coding continues.
- `RED` – material gaps; unblock before cutting code.

## Snapshot
| Artifact | Primary Owner | Key Sources | Status | Highlights |
|----------|---------------|-------------|--------|------------|
| ADRs | SAA | `docs/adr/ADR-index.md` | GREEN | ADR-000…ADR-017 exist (ADR-003 still "Proposed"), plus ADR-004b for DB-per-service; decisions match current modules. |
| Service specs | SDA | `docs/design/services/*.md` | AMBER | Only wagering + settlement have full service briefs; wallet, pool, event, event-info, notification, orchestrator, and sale terminal docs are still missing. |
| Use cases | DEA | `docs/design/domain/usecases/*.md` | GREEN | UC-001…UC-008 + pool lifecycle captured; narratives align with current flows. |
| YAML schemas | DSA | `docs/schemas/**`, `docs/schemas/SCHEMAS.md` | AMBER | Schemas exist (events, accounts, racing) but consumer validation still stubbed (`PayloadValidator` only checks for empty payloads). |
| PlantUML diagrams | SAA / EWA | `docs/design/diagrams/**` | GREEN | Architecture/flow diagrams cover wagering, settlement, workflows, and data paths; keep them synced with new services. |
| Codex-generated Java | SDA | `wagering-service`, `wallet-service`, `pool-service`, `settlement-service`, `event-service`, `event-info-service`, `notification-service`, `orchestrator-service` | AMBER | Domain + adapters exist for most services, but several (wallet/pool/dividend/event-info/notification/orchestrator) still lack migrations, canonical Kafka wiring, or command APIs. |
| Kafka topics | EWA | `docs/design/events/system-event-map.md`, `docs/design/events/flows/*.md` | AMBER | Topic catalog documented, but multiple consumers/producers (pool BetCancelled, notification/orchestrator workflow topics) still hard-code names and bypass `KafkaTopics`. |
| Domain models | DEA | `common/common-domain`, `docs/design/domain/DOMAIN-GLOSSARY.md` | AMBER | Rich domain objects exist, yet duplicates linger inside service modules (wallet/pool). Need canonical diagrams + mapping tables. |
| Workflow specs | EWA | `docs/design/events/sagas/`, `docs/design/events/flows/` | GREEN | PlaceBet saga + workflow diagrams and Mermaid flows reflect ADR-004 orchestration.

## Service Delivery Tracker
| Service | Domain | Status | Missing | Blockers | Tests | Last Checked |
|---------|--------|--------|---------|----------|-------|--------------|
| Wagering Service | Bet, Ticket, Saga | 60% | Outbox + schema-aware Kafka publishing, idempotency persistence, rate-limited APIs | Waiting on shared proto/schema assets | JUnit + slice tests exist; add Testcontainers/Kafka | 2025-12-09 |
| Wallet Service | Ledger, Transactions | 50% | Write APIs (REST/gRPC), datasource config, Flyway, DLQ tests | Needs security & schema decisions | REST + domain unit tests only | 2025-12-09 |
| Bet Pool Service | Pool, Odds | 45% | Kafka topic normalization, Flyway scripts, odds projection hardening | None once Kafka constants shipped | Application + dataaccess tests only | 2025-12-09 |
| Dividend Service | Dividend calc | 35% | Kafka listeners + persistence wiring, protobuf payload mapping | Awaiting pool snapshots + race result feeds | Domain unit tests only | 2025-12-09 |
| Settlement Service | Settlement, Wallet payout | 55% | Canonical Kafka consumers, migrations, integration tests | Needs dividend events + wallet topic parity | Domain tests only | 2025-12-09 |
| Event Service | Races, Meetings | 50% | Service design doc, outbox-backed publisher, migrations | None once docs + proto finish | Controller + domain tests exist | 2025-12-09 |
| Event Info Service | Projections, GraphQL | 30% | GraphQL/SSE, canonical Kafka envelopes, migrations | Dependent on event/event-info schema alignment | REST controller tests only | 2025-12-09 |
| Notification Service | Alerts, Channels | 35% | Topic normalization, template/secret mgmt, dispatch integration tests | Waiting on workflow topic catalog | Controller tests + mocked dispatcher | 2025-12-09 |
| Workflow Orchestrator | Roll bets, workflows | 25% | Canonical envelope/topic usage, outbox publisher, saga monitoring | Needs roll-bet schema + shared proto | Controller/domain tests only | 2025-12-09 |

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

