# Service Modularization and Event Strategy Plan

## 1. Background

Zero Project currently follows a microservice-oriented architecture using:

- REST APIs for synchronous commands and queries.
- Kafka for asynchronous event communication.
- Outbox pattern for reliable event persistence.
- Debezium CDC for publishing committed outbox events to Kafka.

The current concern is not the event-driven architecture itself. The concern is
that too many small services can increase local development complexity, make
debugging harder, slow integration testing, and create premature service
boundaries for supporting capabilities. Not every small capability needs its own
runtime process.

The target is not to remove modularity. The target is to keep clear domain
boundaries, keep event-driven architecture, reduce unnecessary deployable units,
and preserve future extraction options.

## 2. Recommendation Summary

The recommended structure is:

- Keep `wagering-service` as a separate core service.
- Keep `wallet-service` as a separate core money and ledger service.
- Keep `pool-service` as a separate core tote and pool aggregation service.
- Keep `settlement-service` as a separate core post-race financial processing service.
- Move Dividend/Resulting into `settlement-service` as `resulting-module`.
- Keep `event-service` as a separate race and meeting lifecycle service.
- Keep `event-info-service`, but fold `web-publisher-service` into it as `web-publisher-module`.
- Create `integration-service` to contain `file-processing-module`, `data-sync-module`, and `notification-module`.
- Remove or avoid a generic `event-processor-service` unless it has a specific bounded responsibility.
- Do not create `logging-monitoring-service` as a normal business microservice; treat observability as infrastructure and cross-cutting.

## 3. Target Architecture

```text
zero-system
|-- wagering-service
|-- wallet-service
|-- pool-service
|-- settlement-service
|   |-- resulting-module
|   `-- settlement-module
|-- event-service
|-- event-info-service
|   |-- projection-module
|   |-- query-api-module
|   `-- web-publisher-module
`-- integration-service
    |-- file-processing-module
    |-- data-sync-module
    `-- notification-module
```

`wagering-service` is the bet placement entry point. It performs stake
calculation, ticket issuance, wallet debit coordination, pool acceptance
coordination, and publishes wagering events through outbox.

`wallet-service` owns wallet balance and the immutable wallet ledger. It handles
debit, credit, refund, and compensation, and publishes wallet events through
outbox.

`pool-service` owns pool acceptance, pool totals, accepted bet registration into
pools, odds and pool estimation, pool close, and final pool snapshot. It
publishes pool events through outbox.

`settlement-service` contains `resulting-module` and `settlement-module`.
`resulting-module` calculates dividends based on race result and final pool
snapshot. `settlement-module` applies dividends to accepted bets, handles
payouts, refunds, bet settlement, and wallet credit requests. It publishes
settlement events through outbox.

`event-service` owns race meeting lifecycle: race, runner, scratch, open, close,
and result lifecycle. It publishes race lifecycle events.

`event-info-service` owns read-side projections and query APIs for race, pool,
odds, result, dividend, and event information. It contains
`web-publisher-module` for pushing read-side updates to web, mobile, and display
clients.

`integration-service` contains `file-processing-module` for external files and
feeds, `data-sync-module` for downstream synchronization, and
`notification-module` for email, SMS, push, and webhook notifications. It reacts
to events but does not own core betting truth.

## 4. Services That Should Stay Separate

These services should remain separate:

- `wagering-service`
- `wallet-service`
- `pool-service`
- `settlement-service`
- `event-service`

They are core bounded contexts. They own important business state, have distinct
transaction boundaries, may need independent scaling later, and should not become
one large betting-core god service.

`pool-service` and `settlement-service` must not be merged.

Pool is pre-race and during-sales aggregation. Settlement is post-result
financial processing. Pool handles accepted bets and pool totals. Settlement
handles dividends, bet matching, payouts, refunds, and wallet credit requests.
They are related, but they are not the same bounded context.

## 5. Services That Can Become Modules

The following capabilities can be folded into modules:

- Standalone `dividend-service` has been retired; resulting/dividend
  responsibility now lives inside `settlement-service`.
- `web-publisher-service` should become `web-publisher-module` inside `event-info-service`.
- `notification-service` should become `notification-module` inside `integration-service`.
- `file-processing-service` should become `file-processing-module` inside `integration-service`.
- `data-sync-service` should become `data-sync-module` inside `integration-service`.
- `event-processor-service` should be removed or replaced by specific event handlers inside the relevant service.
- `logging-monitoring-service` should become observability infrastructure, not a business service.

## 6. Event-Driven Architecture After Modularization

Moving services into modules does not mean removing Kafka, Outbox, or Debezium.
The architecture remains event-driven.

Use this rule:

- gRPC for cross-service internal synchronous business decisions.
- Direct application interface for same-deployable immediate decisions.
- Internal event handler for local reactions.
- Outbox + Kafka for external durable events.

Use gRPC when a caller in another service needs an immediate business decision
or result. Examples include `wagering-service` calling `wallet-service` to debit
a wallet, `wagering-service` calling `pool-service` to accept a bet, and
`settlement-service` querying a final pool snapshot through an internal
published contract when settlement requires immediate snapshot access.

Use a direct application interface when the caller and callee are modules inside
the same deployable. Examples include `resulting-module` invoking
`settlement-module`, or `web-publisher-module` reading from event-info
projection/query application services.

Use an internal event handler when the reaction is local to the same deployable
and does not require durable cross-service delivery. Examples include
`event-info-service` updating an internal projection and then triggering
`web-publisher-module`, `integration-service` receiving a notification request
and scheduling notification delivery internally, and `settlement-service`
`resulting-module` completing dividend calculation and invoking
`settlement-module` internally.

Use Outbox + Kafka when other services must reliably observe something that
already happened. Examples include:

- `TicketIssued`
- `WalletDebited`
- `WalletCredited`
- `BetAccepted`
- `PoolClosed`
- `PoolSnapshotFinalized`
- `RaceClosed`
- `RaceResultPublished`
- `DividendDeclared`
- `BetSettled`
- `WalletCreditRequested`
- `NotificationRequested`

## 7. Communication Rules

Rule 1: Use gRPC for cross-service internal synchronous business decisions.

Rule 1a: Use direct application interfaces for synchronous decisions between
modules inside the same deployable.

Rule 1b: Use REST for public APIs, admin APIs, operational endpoints, and
read/query APIs.

Rule 2: Use Kafka events for facts that already happened.

Rule 3: Do not use Kafka like RPC for decisions that require immediate response.

Rule 4: Do not directly publish Kafka messages from domain/application services
if the event must be reliable. Save to outbox and let Debezium publish.

Rule 5: Modules inside the same deployable may communicate through application
interfaces or internal event handlers.

Rule 6: Services must not access another service's database tables directly.

Rule 7: Modules must not access another module's repositories or entities
directly unless explicitly part of the same bounded context.

Rule 8: Event contracts must remain versioned and catalogued even when the
producer and consumer are deployed together.

## 7a. Sync Decision Migration Candidates

The current repository has very little core service-to-service REST client
usage. Core workflows mostly communicate asynchronously through
Kafka/Outbox/Debezium. The migration is therefore not a REST-to-gRPC rewrite;
it is a selective async-saga-to-sync-decision migration.

Recommended candidates:

- `wagering-service` to `wallet-service`: synchronous wallet debit through
  gRPC when placing a bet needs an immediate funding decision.
- `wagering-service` to `pool-service`: synchronous pool accept/register bet
  through gRPC when placing a bet needs immediate pool acceptance.
- `settlement-service` to `pool-service`: synchronous final pool snapshot query
  through an internal contract when settlement requires immediate snapshot
  access.
- internal workflow or reinvestment callers to `wagering-service`: keep the
  existing gRPC direction and allow adapter-level conversion from stake amount
  to wagering unit where required.

Kafka/Outbox/Debezium should remain the standard path for durable facts and
side effects after the synchronous decision completes.

## 8. Example Flow: Place Bet

1. Client calls `wagering-service` REST API.
2. Wagering validates the request and calculates stake.
3. Wagering calls `wallet-service` synchronously to debit wallet.
4. Wagering calls `pool-service` synchronously to accept bet into pool.
5. Wagering issues ticket.
6. Wagering saves `TicketIssued` event into outbox.
7. Debezium publishes `TicketIssued` to Kafka.
8. `event-info-service` consumes `TicketIssued` and updates projection.
9. `integration-service` consumes `TicketIssued` if notification is required.

The critical customer outcome remains synchronous. Side effects remain
asynchronous. Kafka is used for facts, not immediate acceptance decisions.

## 9. Example Flow: Race Result and Settlement

1. `event-service` publishes `RaceResultPublished`.
2. `pool-service` has already finalized pool snapshot after race close.
3. `settlement-service` consumes `RaceResultPublished`.
4. `resulting-module` calculates dividends using final pool snapshot.
5. `settlement-module` applies dividends to winning bets.
6. `settlement-service` saves `DividendDeclared`, `BetSettled`, and `WalletCreditRequested` events into outbox.
7. Debezium publishes events to Kafka.
8. `wallet-service` consumes `WalletCreditRequested` and credits wallet.
9. `event-info-service` consumes `DividendDeclared` and `BetSettled` to update read projections.
10. `integration-service` consumes relevant events for notifications or downstream sync.

Pool remains separate from Settlement. Resulting is part of Settlement for MVP
simplicity. Settlement does not directly mutate Pool state.

## 10. Example Flow: Event Info and Web Publishing

1. `event-info-service` consumes domain events from Kafka.
2. `projection-module` updates read-side projections.
3. `query-api-module` serves REST queries.
4. `web-publisher-module` pushes updates to web, mobile, and display clients.

`web-publisher-service` does not need to be a separate process initially because
it publishes read-side updates owned by `event-info-service`. It can remain a
module until independent scaling, independent deployment, or separate ownership
is justified.

## 11. Example Flow: Integration Service

```text
integration-service
|-- file-processing-module
|-- data-sync-module
`-- notification-module
```

Examples:

- `file-processing-module` imports external race card/result files and calls `event-service` APIs or publishes validated import events.
- `data-sync-module` listens to settlement or wallet events and syncs downstream reporting, BI, or accounting systems.
- `notification-module` listens to notification-worthy events and sends email, SMS, push, or webhooks.

These are integration concerns. They do not own core betting truth. Grouping them
reduces service sprawl.

## 12. Decision Matrix

| Option | Development simplicity | Runtime simplicity | Domain clarity | Operational complexity | Scalability | Future extraction | Risk |
|--------|------------------------|--------------------|----------------|------------------------|-------------|-------------------|------|
| A: Keep every capability as a separate microservice | Low | Low | Medium | High | High | High | Too heavy for MVP and local development |
| B: Recommended hybrid structure with core services separate and supporting capabilities modularized | High | Medium-High | High | Medium | Medium-High | High | Requires disciplined module boundaries |
| C: Collapse everything into one modular monolith | High | High | Medium | Low | Low-Medium | Medium | Loses useful service isolation for core domains |
| D: Merge Pool and Settlement | Medium | Medium | Low | Medium | Medium | Low | Rejected because Pool and Settlement are different bounded contexts |

Option B is recommended. Option A may be too heavy for MVP. Option C may lose
useful service isolation for core domains. Option D is rejected because Pool and
Settlement are different bounded contexts.

## 13. Architecture Guardrails

- `pool-service` must not depend on `settlement-service` internals.
- `settlement-service` must not depend on `pool-service` dataaccess or domain internals.
- `settlement-service` may depend only on pool API/client contracts.
- `resulting-module` may call `settlement-module` through application interfaces.
- `event-info-service` must not own write-side business truth.
- `integration-service` must not mutate core domain state directly except through published APIs.
- `notification-module` must not become a business workflow orchestrator.
- Kafka events must use the canonical event envelope.
- Outbox events must remain aligned with event catalog.
- Debezium CDC publishing must remain the standard path for durable cross-service events.

## 14. Proposed Implementation Plan

### Phase 1: Documentation and Inventory

- Document current service list.
- Identify which services are core and which are supporting.
- Add this plan to `docs/plans`.
- Link it from `docs/README.md` or the closest documentation index.

### Phase 2: Consolidate Resulting into Settlement

- Move or document dividend/resulting responsibility under `settlement-service`.
- Keep `resulting-module` separate from `settlement-module`.
- Preserve `DividendDeclared` event contract.

### Phase 3: Fold Web Publisher into Event Info

- Define `web-publisher-module` under `event-info-service`.
- Ensure it reads from event-info projections.
- Avoid direct dependency on write-side services.

### Phase 4: Create Integration Service

- Group file-processing, data-sync, and notification responsibilities.
- Keep each as a module.
- Ensure `integration-service` uses APIs/events rather than direct database access.

### Phase 5: Remove Generic Event Processor

- Replace generic `event-processor-service` with specific event handlers in owning services.
- Each service consumes events relevant to its own responsibility.

### Phase 6: Preserve Kafka/Outbox/Debezium

- Keep event catalog entries.
- Keep outbox publication.
- Keep Debezium CDC.
- Ensure topic naming remains versioned and governed.

### Phase 7: Add Architecture Tests

- Add ArchUnit rules where practical.
- Prevent cross-module, domain, and dataaccess leakage.
- Ensure services/modules depend only on allowed API packages.

### Phase 8: Standardize Internal Sync Decisions on gRPC

- Implement `WalletService` gRPC server for debit first, reusing existing wallet
  application services and preserving wallet outbox events.
- Implement `PoolService` gRPC server for place-bet/accept-bet first, reusing
  existing pool application services and preserving pool outbox events.
- Add wagering outbound ports and gRPC adapters for wallet debit and pool
  accept-bet.
- Switch `wagering-service` place-bet behavior behind a feature flag before
  making sync gRPC the default.
- Keep async compensation for cases where wallet debit succeeds but pool
  acceptance fails.
- Update tests and readiness gates that currently expect `PENDING` or
  `POOL_REQUESTED` immediately after place bet.

Estimated effort:

- Minimal pilot with wallet/pool gRPC servers and wagering adapters: 3-5 days.
- Proper MVP conversion of place bet to synchronous wallet/pool decisions:
  1.5-2.5 weeks.
- Full cleanup of obsolete async request paths and saga states: 3-5 weeks.

## 15. Deliverables

- Create `docs/plans/service-modularization-and-event-strategy-plan.md`.
- Add a link to the new document from `docs/README.md` or the closest documentation index if appropriate.
- Do not change production code unless required for documentation indexing.
- Do not remove Kafka, Outbox, Debezium, or event catalog documentation.
- Run existing documentation verification scripts if available.
- Show the files changed.
- Summarize the final recommendation.

## Final Recommendation

Zero Project should not fully revert to a monolith and should not merge Pool and
Settlement. The recommended direction is a hybrid architecture: keep core domain
services separate, move small supporting capabilities into modules, preserve
Kafka/Outbox/Debezium for durable cross-service events, and use direct
application interfaces or internal event handlers where a separate process is
unnecessary. The architecture remains event-driven, but not every capability
needs its own microservice.
