# ZERO PROJECT - AI ENGINEERING GUIDE

This document explains the repository structure and working model for Codex-assisted engineering.

## Canonical Entry Points
- `README_AI.md`
- `AGENTS.md`
- `.codex/bootstrap.md`
- `.codex/autonomous-runner.md`
- `docs/ai/AI_ASSISTED_DEVELOPER_WORKFLOW.md`

## Repository Structure
Relevant AI-assisted workflow files:

```text
.codex/
  README.md
  bootstrap.md
  autonomous-runner.md
  config.yaml
  prompt.md

scripts/
  start_codex.sh
  run_tasks.sh
  check_event_pipeline.sh
  db_debugger.sh
  bet_trace.sh
  bet_timeline.sh
  debug_system.sh
  generate_event_topology.py

tasks/
  README.md
  001-int001-happy-path.md
  002-int002-runtime-stability.md

docs/ai/
  AI_ASSISTED_DEVELOPER_WORKFLOW.md
  codex-master-slice-prompt.md
  codex-continuous-slice-runner-prompt.md
```

## Architecture Guardrails
- Services are isolated by database ownership.
- Cross-service messaging follows the outbox plus Debezium pattern where documented.
- Kafka topic naming and versioning follow ADR-010.
- Domain logic should not bypass documented messaging boundaries.
- Contracts and OpenAPI specs must be updated in the same slice when interfaces change.

## Autonomous Coding Support
The repository supports bounded autonomous coding through:

- task files under `tasks/`
- bootstrap context under `.codex/`
- post-slice verification using `tools/verify-docs.sh` and `scripts/run_contract_tests.sh`
- local diagnostics for Kafka and database workflows
- generated topology in `docs/architecture/kafka-topology.puml`

## Task Runner
Run all queued tasks:

```bash
scripts/run_tasks.sh
```

Run a single task:

```bash
scripts/run_tasks.sh tasks/001-int001-happy-path.md
```

## Debugging Toolkit
- `scripts/check_event_pipeline.sh` inspects documented Kafka topics and connector status.
- `scripts/db_debugger.sh` inspects wagering, pool, settlement, and wallet persistence state.
- `scripts/bet_trace.sh <identifier>` traces a business identifier across local databases.
- `scripts/bet_timeline.sh <identifier>` combines DB tracing with Kafka sampling.
- `scripts/debug_system.sh [identifier]` runs event and database diagnostics together.

For INT-001 specifically, Kafka Connect is mandatory for a complete run. Without it, CDC/outbox verification is incomplete and the run is partial only.

## Event Topology Generator
Generate the current PlantUML topology file:

```bash
python3 scripts/generate_event_topology.py
```

The generator uses `docs/contracts/events/event-catalog.yaml` as the canonical input and augments it with code-level consumer discovery.

## Next Reference
For the day-to-day workflow, use `docs/ai/AI_ASSISTED_DEVELOPER_WORKFLOW.md`.
