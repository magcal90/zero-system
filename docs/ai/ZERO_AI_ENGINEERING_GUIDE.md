# ZERO PROJECT – AI ENGINEERING GUIDE

This document explains how the Zero Project repository is structured to support AI-assisted development using Codex CLI.

---

# Repository Structure

.agent/
AGENT_RULES.md
START_PROMPT.md
SYSTEM_MAP.md

.codex/skills/
build-all
start-stack
run-int001
check-events
check-db
bet-trace
generate-topology
verify-system

scripts/
check_event_pipeline.sh
db_debugger.sh
bet_trace.sh
bet_timeline.sh
debug_system.sh
generate_event_topology.py
run_tasks.sh

tasks/
001-int001-happy-path.md
002-int002-runtime-stability.md

docs/
architecture/
adr/

---

# AI Task Execution Flow

tasks  
↓  
codex exec  
↓  
code changes  
↓  
build and integration tests  
↓  
event + database diagnostics  
↓  
next task

---

# Architecture Guardrails

Agents must follow these rules:

- Services are isolated (database-per-service)
- Events must use Outbox + Debezium
- Kafka is the communication layer
- Saga orchestration coordinates cross-service workflows
- Domain logic must not publish Kafka events directly

---

# Debugging Toolkit

The repository includes multiple debugging tools.

### Event pipeline debugger

scripts/check_event_pipeline.sh

Checks Kafka topics to ensure events flow through services.

---

### Database debugger

scripts/db_debugger.sh

Inspects key tables:

- outbox_event
- wallet_transaction
- pool_bet
- settlement

---

### Bet timeline viewer

scripts/bet_timeline.sh <bet_id>

Reconstructs the lifecycle of a bet across services.

---

### Full system diagnostics

scripts/debug_system.sh

Runs event and database checks together.

---

# Kafka Topology Generator

scripts/generate_event_topology.py

Scans the repository to detect:

- Kafka publishers
- Kafka listeners

Outputs a PlantUML diagram showing:

service → topic → consumer

Usage:

python scripts/generate_event_topology.py > docs/architecture/kafka-topology.puml

---

# Autonomous Task Runner

scripts/run_tasks.sh

Executes tasks sequentially:

for task in tasks/[0-9]*.md
do
codex exec "Read .agent/START_PROMPT.md and implement $task"
./scripts/debug_system.sh
done

This enables semi-autonomous engineering.

---

# Typical Workflow

1. Add a task

tasks/003-new-feature.md

2. Run Codex

codex exec "Implement tasks/003-new-feature.md"

3. Verify system

scripts/debug_system.sh

4. Inspect event pipeline

scripts/check_event_pipeline.sh

5. Trace a bet

scripts/bet_timeline.sh <bet_id>

---

# Benefits

This setup enables:

- AI-assisted development
- faster debugging of distributed workflows
- architecture consistency
- easier developer onboarding

---

# Future Enhancements

Possible improvements:

- Saga state visualizer
- Race jump load simulator
- Event replay tooling
- Automated integration pipelines