# Task 030: Observability and Recovery Operations

## Status
Completed.

## Goal
Improve operator visibility and recovery handling for orchestrator workflow failures/stalls without changing happy-path behavior.

## Scope
- Add workflow-centric metrics for command handling, event consume outcomes, dead-letter outcomes, and published domain events.
- Add stronger workflow log correlation on event intake.
- Extend DB diagnostics to include orchestrator workflow records.
- Publish a runnable operator recovery runbook for stuck workflows.

## Changes Delivered
1. Orchestrator metrics recorder abstraction + Micrometer implementation:
   - `orchestrator.workflow.command.count`
   - `orchestrator.workflow.command.latency`
   - `orchestrator.workflow.event.consumed.count`
   - `orchestrator.workflow.event.deadletter.count`
   - `orchestrator.workflow.event.published.count`
2. `KafkaWorkflowListener` now records consume outcomes and dead-letter reasons and logs correlation context for processed events.
3. `scripts/db_debugger.sh` now includes orchestrator workflow snapshots and identifier tracing.
4. New recovery runbook:
   - `docs/deployment/WORKFLOW-RECOVERY-RUNBOOK.md`

## Acceptance Check
- Stuck/failing workflow diagnosis can be performed via:
  - `./scripts/debug_system.sh --int001`
  - `./scripts/db_debugger.sh <workflowId|betId|requestId>`
  - `./scripts/check_event_pipeline.sh --int001`
- Recovery procedure is documented and runnable via runbook commands.

## Regression Gate
- `./scripts/verify_runtime_mvp.sh`
- `./scripts/debug_system.sh --int001`
