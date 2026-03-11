# AI-Assisted Developer Workflow

## Purpose
This document defines the default workflow for Codex-assisted engineering in this repository.

## Session Bootstrap
Start from:

1. `README_AI.md`
2. `AGENTS.md`
3. `CONTRIBUTING.md`
4. `docs/PROMPTS.md`
5. `.codex/bootstrap.md`

Use `scripts/start_codex.sh` to print the bootstrap context before launching Codex.

## Single-Slice Workflow
Use this mode when you want Codex to inspect and implement only one bounded change.

1. Select the relevant docs and contracts first.
2. Choose or write a slice prompt.
3. Keep the change bounded to one task, bug, or reviewable change set.
4. Run verification after the slice.
5. Regenerate topology if messaging changed.

Default verification:

```bash
tools/verify-docs.sh
scripts/run_contract_tests.sh
```

## Autonomous Runner Workflow
Use this mode when Codex should execute multiple bounded tasks sequentially.

1. Create or update task files in `tasks/`.
2. Review `.codex/autonomous-runner.md`.
3. Run `scripts/run_tasks.sh`.
4. Let the runner process one task at a time.
5. Stop on conflicts, missing specs, or verification failures.

## Kafka And Database Debugging Workflow
Use these scripts when a slice touches asynchronous or outbox-backed behavior.

- `scripts/check_event_pipeline.sh`
- `scripts/db_debugger.sh`
- `scripts/bet_trace.sh <identifier>`
- `scripts/bet_timeline.sh <identifier>`
- `scripts/debug_system.sh [identifier]`

These scripts are local diagnostics for the Docker Compose stack. They are intended to support investigation, not to replace service tests.

For INT-001, Kafka Connect is mandatory for a complete run. Without it, CDC/outbox verification is incomplete and the run is partial only.

## Event Topology Workflow
The canonical event source is `docs/contracts/events/event-catalog.yaml`.

Generate topology with:

```bash
python3 scripts/generate_event_topology.py
```

This refreshes `docs/architecture/kafka-topology.puml`.

## Stop Conditions
Stop and escalate instead of guessing when you hit:

- contract conflicts
- missing specification
- approval-required action
- unrepairable build or test failure
- ambiguous business rule
