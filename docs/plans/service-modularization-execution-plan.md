# Service Modularization Execution Plan

Status: active
Date: 2026-05-20

## Purpose

This plan turns the service modularization strategy into executable slices.
It does not authorize a broad runtime merge in one change. The repository still
contains standalone deployable services for Dividend and Notification, so the
first implementation phase must preserve runtime behavior while tightening
target-state ownership and guardrails.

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
| Dividend/Resulting | `dividend-service` | supporting capability | move into Settlement as resulting responsibility |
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
- standalone Dividend and Notification are marked as current topology, not final target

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

Status: deferred.

Reason:

- `dividend-service` is currently a full deployable service with API, domain,
  persistence, messaging, and boot modules.
- A physical move would affect runtime wiring, Debezium/outbox ownership,
  Docker/Compose wiring, OpenAPI, and event consumers.
- The safe immediate implementation is guardrails plus checklist, not a partial
  code move.

Next implementation sequence:

1. Extract resulting domain calculation into a Settlement-owned package/module.
2. Add Settlement-side application service for dividend declaration.
3. Add Settlement-side outbox publisher for `DividendDeclared`.
4. Add migration compatibility so Event Info and Settlement tests pass with the
   same contract.
5. Retire standalone Dividend boot only after runtime proof passes.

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

Status: documentation/guardrail proof completed; runtime move proof deferred.

Current verification for this pass:

- documentation lint
- docs navigation check
- targeted architecture guardrail test

Runtime proof should be run only after a behavior move, such as moving resulting
into Settlement or notification into Integration.

## Next Code Migration Recommendation

The first real code migration should be Dividend/Resulting into Settlement, but
only as a controlled multi-step branch:

1. Settlement-owned resulting domain package.
2. Settlement resulting application service.
3. Settlement outbox publisher for `DividendDeclared`.
4. Event Info and settlement consumers unchanged at contract level.
5. Runtime proof replacing standalone Dividend.
6. Remove standalone Dividend boot/deployable.

Do not move Pool and Settlement together.

