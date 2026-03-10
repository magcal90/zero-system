# Zero Project – Codex Automation Prompts

This document contains copy-paste prompts for setting up the AI-assisted engineering environment for the Zero Project.

---

## 1. Prompt – Create AI Engineering Environment

Run:

codex exec

Then paste:

Create an AI-assisted engineering environment for this repository.

Goals:
1. Enable Codex to autonomously implement engineering tasks.
2. Provide architecture guardrails so code changes respect the system design.
3. Provide operational scripts for debugging event-driven microservices.

Create the following structure if missing:

.agent/
.codex/skills/
tasks/
scripts/
docs/architecture/

Do not modify existing business code.

Create the following files with clear documentation.

.agent/AGENT_RULES.md  
.agent/START_PROMPT.md  
.agent/SYSTEM_MAP.md

tasks/README.md  
scripts/run_tasks.sh

Also create debugging toolkit scripts:

scripts/check_event_pipeline.sh  
scripts/db_debugger.sh  
scripts/bet_trace.sh  
scripts/bet_timeline.sh  
scripts/debug_system.sh  
scripts/generate_event_topology.py

---

## 2. Prompt – Create Codex Skills

Create folder:

.codex/skills/

Add scripts:

build-all  
start-stack  
reset-stack  
run-int001  
check-events  
check-db  
bet-trace  
generate-topology  
verify-system

Example commands:

build-all:
mvn clean package

start-stack:
docker compose up -d

reset-stack:
docker compose down
docker compose up -d

run-int001:
./scripts/run_int001_happy_path.sh

check-events:
scripts/check_event_pipeline.sh

check-db:
scripts/db_debugger.sh

bet-trace:
scripts/bet_timeline.sh "$1"

generate-topology:
python scripts/generate_event_topology.py > docs/architecture/kafka-topology.puml

verify-system:
scripts/debug_system.sh

---

## 3. Prompt – Event Pipeline Debugger

Create:

scripts/check_event_pipeline.sh

Inspect Kafka topics:

zero.wagering.evt.v1  
zero.wallet.evt.v1  
zero.pool.evt.v1  
zero.dividend.evt.v1  
zero.settlement.evt.v1

Use kafka-console-consumer to read one message from each topic.

---

## 4. Prompt – Database Debugger

Create:

scripts/db_debugger.sh

Queries:

SELECT event_type, aggregate_id, created_at
FROM outbox_event
ORDER BY created_at DESC
LIMIT 20;

SELECT wallet_id, amount, type, reference_id, created_at
FROM wallet_transaction
ORDER BY created_at DESC
LIMIT 20;

SELECT pool_id, bet_id, stake, created_at
FROM pool_bet
ORDER BY created_at DESC
LIMIT 20;

SELECT bet_id, payout, status, created_at
FROM settlement
ORDER BY created_at DESC
LIMIT 20;

---

## 5. Prompt – Bet Timeline Viewer

Create:

scripts/bet_timeline.sh

Usage:

./scripts/bet_timeline.sh <bet_id>

Queries:

SELECT event_type, aggregate_id, created_at
FROM outbox_event
WHERE aggregate_id = '<bet_id>';

SELECT type, amount, reference_id, created_at
FROM wallet_transaction
WHERE reference_id = '<bet_id>';

SELECT pool_id, bet_id, stake, created_at
FROM pool_bet
WHERE bet_id = '<bet_id>';

SELECT bet_id, payout, status, created_at
FROM settlement
WHERE bet_id = '<bet_id>';

Merge results into timeline output.

---

## 6. Prompt – Kafka Topology Generator

Create:

scripts/generate_event_topology.py

Scan Java files for:

KafkaTemplate publish  
@KafkaListener topics

Generate PlantUML diagram mapping:

service → topic → consumer

---

## 7. Prompt – Autonomous Task Runner

Create:

scripts/run_tasks.sh

Logic:

for task in tasks/[0-9]*.md
do
echo "Running $task"
codex exec "Read .agent/START_PROMPT.md and implement $task"
./scripts/debug_system.sh
done

---

## 8. Prompt – System Verification Script

Create:

scripts/verify_system.sh

Commands:

mvn clean package  
docker compose up -d

./scripts/run_int001_happy_path.sh  
./scripts/check_event_pipeline.sh  
./scripts/db_debugger.sh

python scripts/generate_event_topology.py > docs/architecture/kafka-topology.puml