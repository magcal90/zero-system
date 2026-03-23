
# Workflow Orchestrator Service — Service-Level Design

**Scope:** Coordinate multi-step workflows with a current implementation focus on **Roll Bets**. The broader operational-job scope (file ingest, web publishing) remains design intent rather than active implemented behavior.

## Responsibilities
- Listen to domain events and advance workflow state.
- Maintain lightweight workflow state with **saga pattern** semantics.
- Publish roll-bet continuation/completion events derived from persisted workflow transitions.

## Key Workflows

### 1) Roll Bet Orchestration
- **Triggers:** `RollBetPlaced` (from Wagering, per active event catalog)
- **Logic:**
  - Start a workflow on `roll-bet.placed.v1`.
  - Record each settled leg from Kafka `leg.settled.v1` (plus API compatibility endpoint).
  - Publish `roll-bet.continued.v1` or `roll-bet.completed.v1` from workflow domain events.
- **Kafka contracts (canonical):**
  - Consume `roll-bet.placed.v1` on `zero.wagering.evt.v1`
  - Consume `leg.settled.v1` on `zero.settlement.evt.v1`
  - Publish `roll-bet-continued`, `roll-bet-completed` on `zero.orchestrator.evt.v1`
  - Canonical envelope `event_type` values:
    - `roll-bet.placed.v1`
    - `roll-bet.continued.v1`
    - `roll-bet.completed.v1`
  - Temporary compatibility: legacy inbound `roll-bet-placed` remains accepted during migration.
- **State Key:** `multiLegBetId`

### 2) File Processing / SFTP
- This remains a planned extension. No implemented file-processing orchestration path is present in the current service modules.

## Delivery Guarantees
- Consume with **at-least-once** from Kafka for the initial roll-bet start event.
- Consume with **at-least-once** from Kafka for leg progression (`leg.settled.v1` on `zero.settlement.evt.v1`).
- REST `recordLegSettled` remains as a compatibility/manual path.
- Persist workflow state durably and treat `workflowId` as the idempotency boundary for `startWorkflow`.
- Current implementation publishes workflow events through `KafkaTemplate`; the broader command-driving/outbox design remains future work.

## Failure & Retry
- Explicit retry/backoff orchestration and compensation handlers are not yet implemented in this service.
- Failure is currently represented as workflow state plus a published `roll-bet.completed.v1` event with a terminal failed/lost-style status payload.

## Observability
- Metrics (Micrometer):
  - `orchestrator.workflow.command.count`
  - `orchestrator.workflow.command.latency`
  - `orchestrator.workflow.event.consumed.count`
  - `orchestrator.workflow.event.deadletter.count`
  - `orchestrator.workflow.event.published.count`
- Listener logs include `topic`, `eventType`, `correlationId`, `workflowId`, `betId`, and `legNumber` (where applicable).
- Runtime inspection path:
  - Workflow API: `/api/v1/workflows`
  - DB/Kafka diagnostics: `./scripts/debug_system.sh --int001`, `./scripts/db_debugger.sh <identifier>`
  - Recovery guide: `docs/deployment/WORKFLOW-RECOVERY-RUNBOOK.md`

## Security
- Commands authenticated by internal mTLS and signed JWT (`aud=orchestrator`).

The current controller is a plain Spring REST surface in the local stack; the stricter internal-auth posture remains a deployment/security hardening target.
