# Service Modularization Execution Plan

Status: active
Date: 2026-05-20

## Purpose

This plan turns the service modularization strategy into executable slices.
It does not authorize a broad runtime merge in one change. The repository still
contains a standalone deployable Notification service. The old standalone
Dividend deployable has been removed after Settlement-owned resulting cutover
proof, so future phases must preserve Settlement ownership of resulting while
tightening the remaining target-state ownership and guardrails.

Primary strategy:

- keep core domain services separate
- fold supporting capabilities into modules only when the code boundary is ready
- preserve Kafka, Outbox, Debezium, and event contracts
- avoid Pool/Settlement merging

Canonical strategy source:

- `docs/plans/service-modularization-and-event-strategy-plan.md`

## Current Topology Inventory

| Area | Current Repository Topology | Target Classification | Target Direction |
|---|---|---|---|
| Wagering | `wagering-service` | core service | keep separate |
| Wallet | `wallet-service` | core service | keep separate |
| Pool | `pool-service` | core service | keep separate |
| Settlement | `settlement-service` | core service | keep separate |
| Dividend/Resulting | `settlement-service` resulting package | supporting capability inside Settlement | keep inside Settlement; do not recreate standalone Dividend |
| Event | `event-service` | core service | keep separate |
| Event Info | `event-info-service` | core read-side service | keep separate with projection/query/web-publisher modules |
| Web Publisher | `infrastructure/web-publisher` | supporting module | fold under Event Info target boundary where runtime feature requires it |
| Notification | `notification-service`, `infrastructure/notification` | supporting capability | move into Integration as notification module |
| File Processing | `infrastructure/file-processing` | supporting module | place under Integration boundary |
| Data Sync | `infrastructure/data-sync` | supporting module | place under Integration boundary |
| Orchestrator | `orchestrator-service` | bounded workflow service | keep only for explicit workflows, not generic processing |
| Logging/Monitoring | `infrastructure/logging-monitoring` | infrastructure | keep as infrastructure, not business service |
| Online Sale | `online-sale-service` | channel/facade service | keep separate until channel strategy changes |
| Sale Terminal | `sale-terminal-service` | deferred channel | keep placeholder/deferred |

## Slice Status

### Slice 1: Current Topology Inventory

Status: completed in this plan.

Outcome:

- current services and infrastructure modules are classified above
- target service/module role is explicit
- standalone Notification remains current topology but not final target
- standalone Dividend has been retired; resulting/dividend calculation now
  belongs to Settlement

### Slice 2: Dividend To Settlement Planning

Status: completed as a migration checklist.

Dividend/Resulting must move only after these conditions are met:

- Settlement owns the resulting application interface.
- Dividend calculation logic is available inside Settlement without depending on
  standalone Dividend service adapters, boot, API, or persistence internals.
- `DividendDeclared` contract remains stable or is versioned through the event
  catalog before changing.
- Settlement can publish resulting facts through its own outbox path.
- Current Dividend runtime proof has a replacement proof under Settlement.

Preserve:

- `DividendDeclared`
- settlement completion events
- wallet credit request behavior
- finance truth evidence

### Slice 3: Dividend To Resulting Module Implementation

Status: completed by Slice 3i.

Implemented in the first runtime-safe pass:

- Settlement now has `ResultingDeclarationService`.
- The service calculates from `PoolSnapshotData` plus `RaceResultPublishedData`
  and delegates to Settlement's existing `DividendDeclarationService`.
- Settlement can publish `DividendDeclared` through its own event gateway/outbox
  path when enabled.
- The first compatibility guard is present:
  `zero.settlement.resulting.publisher-enabled=false` by default, so standalone
  Dividend remains the active runtime publisher until cutover proof is ready.

Completed follow-up:

- physical removal of the standalone `dividend-service`
- Compose/runtime cutover to Settlement resulting
- replacement INT-001 and cutover runtime proof
- movement of calculation code under Settlement-owned package

### Slice 3a: Settlement Resulting Input Persistence And Consumers

Status: implemented behind compatibility guard.

Implemented:

- Settlement-owned persistence for pending pool snapshots.
- Settlement-owned persistence for pending race results.
- Settlement-owned declaration marker to avoid duplicate declarations per
  pool/race.
- Settlement `PoolSnapshotConsumer` for `pool.snapshot.v1`.
- Settlement `RaceResultPublishedConsumer` for `race.result.published.v1` and
  existing compatibility names.
- `ResultingCoordinationService` stores whichever input arrives first and calls
  `ResultingDeclarationService` once both inputs are available.

Compatibility:

- consumers may persist inputs while standalone Dividend remains active
- `DividendDeclared` publishing remains disabled unless
  `zero.settlement.resulting.publisher-enabled=true`
- this prevents duplicate dividend declarations during the transition

### Slice 4: Event Info Web Publisher Planning

Status: completed as target-boundary planning.

Current topology:

- `infrastructure/web-publisher` exists as an infrastructure module.
- No standalone `web-publisher-service` deployable is listed in the root build.

Target:

- keep web publishing as an Event Info module/capability
- read only from Event Info projections or query application interfaces
- do not let web publishing own write-side betting truth

### Slice 5: Notification To Integration Planning

Status: completed as target-boundary planning.

Current topology:

- `notification-service` is standalone and implemented
- `infrastructure/notification` also exists as a scaffold/supporting module

Target:

- move notification into future `integration-service/notification-module`
- preserve dispatch behavior and outcome evidence
- keep notification from becoming a business workflow orchestrator

### Slice 6: Create Integration Service Skeleton

Status: deferred.

Reason:

- Current `infrastructure/file-processing`, `infrastructure/data-sync`, and
  `infrastructure/notification` already exist as module-level scaffolding.
- Creating another empty deployable now would add complexity before behavior is
  ready to move.

Next implementation trigger:

- at least one supporting capability is ready to move under one boot/runtime
  boundary with tests and Compose changes.

### Slice 7: Move Notification Into Integration

Status: deferred.

Next implementation sequence:

1. Define `integration-service` parent and module layout.
2. Move notification application/domain behavior under integration boundary.
3. Preserve Kafka subscriptions and dispatch endpoints.
4. Update Docker/Compose and readiness scripts.
5. Run notification runtime proof.

### Slice 8: File Processing / Data Sync Alignment

Status: completed as classification.

Current topology:

- both are infrastructure modules, not standalone business services.

Target:

- keep them as Integration modules when Integration is created
- avoid creating empty runtime processes

### Slice 9: Remove Generic Event Processor Concept

Status: completed as guardrail direction.

Current topology:

- no root `event-processor-service` deployable exists.

Target:

- keep event handlers inside owning services
- do not add a generic event processor unless a bounded responsibility is
  explicitly approved

### Slice 10: Observability Boundary Cleanup

Status: completed as direction and diagram alignment.

Target:

- Actuator stays lightweight for health/readiness/liveness
- OTel + LGTM stay the telemetry data plane
- logging/monitoring is infrastructure, not a business microservice

### Slice 11: Architecture Guardrails

Status: completed in this pass.

Implemented:

- ArchUnit guardrail test for modularization boundaries:
  - Pool must not depend on Settlement or Dividend internals.
  - Settlement must not depend on Pool internals.
  - Settlement must not depend on standalone Dividend service internals.
  - Event Info must not depend on write-side service internals.
  - Notification must not depend on core betting service internals.
  - Orchestrator must not depend on service persistence internals.

### Slice 12: Runtime Proof And Final Cleanup

Status: targeted foundation proof completed; full runtime move proof deferred.

Current verification for this pass:

- documentation lint
- docs navigation check
- targeted architecture guardrail test
- targeted Settlement resulting declaration tests
- Settlement API compile

Runtime proof should be run only after a behavior move, such as moving resulting
into Settlement or notification into Integration.

### Slice 3b: Settlement Resulting Passive Runtime Proof

Status: runtime verified on 2026-05-31; historical only after Slice 3i.

The passive proof depended on the old standalone Dividend runtime and
`./scripts/check_settlement_resulting_passive_mode.sh`. Both were removed when
standalone Dividend was physically retired. Do not use this as a current
verification command.

Runtime mode:

- standalone `dividend-service` remains active
- `settlement-service` explicitly runs with
  `ZERO_SETTLEMENT_RESULTING_PUBLISHER_ENABLED=false`
- Settlement resulting consumers may persist `PoolSnapshot` and
  `RaceResultPublished` inputs
- Settlement must not create dividend declaration markers or publish
  `DividendDeclared` in this passive mode

Proof command:

```bash
INT001_DIVIDEND_SERVICE_ENABLED=true \
ZERO_SETTLEMENT_RESULTING_PUBLISHER_ENABLED=false \
./scripts/run_int001_happy_path.sh
```

Acceptance criteria:

- `settlement_resulting_pool_snapshot` contains runtime-captured snapshots
- `settlement_resulting_race_result` contains runtime-captured race results
- `settlement_resulting_dividend_declaration` remains empty while the publisher
  flag is disabled
- `dividend-service` remains the active dividend publisher

Verified evidence:

- INT-001 end-to-end flow passed in passive mode.
- The retired passive-mode checker passed with
  `snapshots=1 raceResults=1 declarations=0`.

### Slice 3c: Settlement Resulting Isolated Cutover Proof

Status: runtime verified on 2026-05-31.

Runtime mode:

- `dividend-service` is not started by the INT-001 proof script
- `settlement-service` runs with
  `ZERO_SETTLEMENT_RESULTING_PUBLISHER_ENABLED=true`
- Settlement resulting consumers persist pool snapshot and race result inputs
- Settlement publishes `DividendDeclared` to the unchanged canonical
  `zero.dividend.evt.v1` topic through the Settlement outbox
- Settlement consumes the unchanged `DividendDeclared` contract and creates bet
  settlement records

Proof command:

```bash
INT001_DIVIDEND_SERVICE_ENABLED=false \
ZERO_SETTLEMENT_RESULTING_PUBLISHER_ENABLED=true \
./scripts/run_int001_happy_path.sh

./scripts/check_settlement_resulting_cutover_mode.sh
```

Acceptance criteria:

- `dividend-service` is not running
- `settlement_resulting_pool_snapshot` contains runtime-captured snapshots
- `settlement_resulting_race_result` contains runtime-captured race results
- `settlement_resulting_dividend_declaration` contains at least one marker
- Settlement `outbox_event` contains `betting.dividend.declared.v1` routed to
  `zero.dividend.evt.v1`
- `bet_settlement` contains records created from the Settlement-published
  dividend event

Verified evidence:

- INT-001 end-to-end flow passed with standalone `dividend-service` disabled.
- `./scripts/check_settlement_resulting_cutover_mode.sh` passed with
  `snapshots=1 raceResults=1 declarations=1 dividendOutbox=1 betSettlements=2`.

## Next Code Migration Recommendation

The Dividend/Resulting migration is complete at deployable level. The next
steps are:

1. Expand runtime proof from INT-001 to the full MVP bet-type matrix.
2. Keep Settlement as the only resulting/dividend calculation owner.
3. Continue Notification/Integration modularization only after the core
   correctness proof is stable.

### Slice 3d: Settlement Official Dividend Read API

Status: runtime verified on 2026-05-31.

- Added `GET /api/v1/dividends/races/{raceId}` under `settlement-service`.
- Preserved the existing Race Portal response contract.
- Switched the Compose Race Portal default official-dividend URL from
  standalone Dividend to Settlement.
- Kept the canonical `zero.dividend.evt.v1` topic unchanged.

Verified evidence:

- Cutover INT-001 passed with standalone Dividend disabled.
- Settlement returned official dividends from
  `GET /api/v1/dividends/races/{raceId}`.
- Race Portal returned `officialDividends.win=1.00` and
  `sourceStatus.dividend.available=true` through Orchestrator.

Do not move Pool and Settlement together.

### Slice 3e: Settlement Resulting Runtime Default

Status: runtime verified on 2026-05-31.

- Changed Compose so Settlement resulting publication defaults to enabled.
- Originally moved standalone `dividend-service` behind the explicit
  `legacy-dividend` Compose profile; Slice 3i later removed both the service
  and the profile.
- Changed INT-001, product showcase, randomized scenario, readiness image
  checks, LGTM readiness, and metrics smoke checks so the normal runtime does
  not require standalone Dividend.
- Historical passive regression proof was available through:

```bash
INT001_DIVIDEND_SERVICE_ENABLED=true \
ZERO_SETTLEMENT_RESULTING_PUBLISHER_ENABLED=false \
./scripts/run_int001_happy_path.sh
```

The standalone source module is no longer present after Slice 3i.

Verified evidence:

- Default `SKIP_COMPOSE_BUILD=true ./scripts/run_int001_happy_path.sh` passed
  with standalone Dividend absent.
- `./scripts/check_settlement_resulting_cutover_mode.sh` passed with
  `snapshots=1 raceResults=1 declarations=1 dividendOutbox=1 betSettlements=2`.
- Explicit legacy-profile passive INT-001 passed.
- The retired passive-mode checker passed with
  `snapshots=1 raceResults=1 declarations=0`.

### Slice 3f: Settlement Dividend Read Persistence

Status: runtime verified on 2026-05-31.

- Replaced the temporary in-memory Settlement dividend repository with a
  Settlement-owned JPA adapter.
- Added the `settlement_declared_dividend` table and race/declaration-time
  lookup index.
- Kept the existing Settlement official-dividend HTTP response contract
  unchanged.

Verified evidence:

- Focused `JpaDividendRepositoryTest` passed.
- Settlement boot compile passed.
- Default INT-001 passed with standalone Dividend absent.
- The official-dividend query returned the same declaration before and after
  recreating the `settlement-service` container against the same Postgres
  volume.

The remaining standalone Dividend removal work is now source-reference
inventory and transitional package cleanup, not runtime read durability.

### Slice 3g: Standalone Dividend Reference Inventory

Status: implemented on 2026-06-04.

Inventory result:

- Runtime default references are mostly removed; standalone Dividend remains
  available only for explicit passive regression via the `legacy-dividend`
  Compose profile.
- Settlement still depends on `dividend-domain-core` as a transitional
  calculation library.
- At inventory time, the root Maven build still included `dividend-service`,
  so physical source deletion was deferred until calculation code and tests
  were moved or renamed. Slice 3i completed that removal.
- Race Portal had one stale Java fallback URL to standalone Dividend; this was
  corrected to Settlement.

Next required cleanup before physical removal after this inventory:

1. Move or rename `dividend-domain-core` calculation code under Settlement.
2. Remove or migrate standalone Dividend boot/api/messaging/persistence module
   tests and generated docs references.
3. Remove the legacy Debezium connector and passive-mode runtime checks only
   after the replacement calculation package is verified.

### Slice 3h: Settlement-Owned Dividend Calculation Core

Status: implemented on 2026-06-04.

- Copied the existing dividend calculation domain classes into
  `settlement-domain-core` under
  `com.zero.settlement.domain.core.resulting`.
- Switched Settlement resulting use cases and canonical selection tests to the
  Settlement-owned package.
- Removed `settlement-usecase` dependency on `dividend-domain-core`.
- Kept the old standalone Dividend source package in place for a later physical
  removal slice.

Verified evidence:

- Settlement domain/usecase/API targeted resulting tests passed.
- Canonical selection and modularization guardrail tests passed.

Next cleanup:

- Remove stale historical references from non-canonical docs as time allows.

### Slice 3i: Standalone Dividend Physical Removal

Status: implemented on 2026-06-04.

- Removed the standalone `dividend-service` source tree, root Maven module,
  boot/runtime Compose service, LGTM overlay, CI workflow, OpenAPI spec,
  Debezium connector, and passive-mode proof scripts.
- Updated architecture tests, contract tests, service docs, OpenAPI docs,
  event topology docs, and runtime scripts so Settlement is the only active
  resulting/dividend producer.
- Preserved the canonical `zero.dividend.evt.v1` topic and
  `DividendDeclared` contract.

Verified evidence:

- `mvn -q -pl tests/contract-tests -am test`
- `mvn -q -pl tests/unit-tests -am test`
- `mvn -q -pl settlement-service -am test`
- `./scripts/run_int001_happy_path.sh`
- `./scripts/check_settlement_resulting_cutover_mode.sh`
