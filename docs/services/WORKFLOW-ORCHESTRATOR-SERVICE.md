
# Workflow Orchestrator Service — Service-Level Design

**Scope:** Coordinate multi-step, event-driven workflows that span services, with a primary focus on **Roll Bets** and operational jobs (file ingest, web publishing).

## Responsibilities
- Listen to domain events and **drive next actions** via commands.
- Maintain lightweight workflow state with **saga pattern** semantics.
- Guarantee **exactly-once logical progression** using workflow instance IDs and idempotent emissions.

## Key Workflows

### 1) Roll Bet Orchestration
- **Triggers:** `RollBetPlaced` (from Wagering, per active event catalog)
- **Logic:**
  - If leg WON → compute carry-forward stake → emit `PlaceBetRequested` for next leg via Wagering.
  - If leg LOST → mark `RollBetCompleted`.
  - If VOID/REFUND → compute new stake rules → continue or end based on product rules.
- **Kafka contracts (canonical):**
  - Consume `roll-bet-placed` on `zero.wagering.evt.v1`
  - Publish `roll-bet-continued`, `roll-bet-completed` on `zero.orchestrator.evt.v1`
  - Canonical envelope `event_type` values:
    - `roll-bet.placed.v1`
    - `roll-bet.continued.v1`
    - `roll-bet.completed.v1`
  - Temporary compatibility: legacy inbound `roll-bet-placed` remains accepted during migration.
- **State Key:** `multiLegBetId`

### 2) File Processing / SFTP
- **Triggers:** `FileArrived` (from File Processing)
- **Actions:** Validate, transform, route via `DataSyncRequested`, notify via `NotificationRequested`.

## Delivery Guarantees
- Consume with **at-least-once**, but enforce **idempotent workflow transitions** by persisting `(workflowInstanceId, stepId)` in a durable store.  
- Use **Outbox** to publish commands (`PlaceBetRequested`, `WebPublishRequested`) transactionally with state updates.

## Failure & Retry
- Step retries with exponential backoff (configurable).
- Compensation handlers for timeouts (e.g., cancel pending bet if next leg doesn't open in time).
- DLQ per workflow category: `orchestrator.rollbet.dlq`, `orchestrator.ops.dlq`.

## Observability
- Metrics: `workflow_step_latency_ms`, `workflow_retries_total`, `workflow_dlq_total`.
- Tracing: propagate `traceparent`, include `workflowInstanceId`.
- Admin: `/internal/workflows/{id}` to inspect current state (read-only).

## Security
- Commands authenticated by internal mTLS and signed JWT (`aud=orchestrator`).
