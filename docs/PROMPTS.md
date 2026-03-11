# PROMPTS.md

## Overview
Example prompts for Codex in Zero Project.

## Session Bootstrap
Start a Codex session with:

```text
For this conversation, follow README_AI.md, AGENTS.md, CONTRIBUTING.md, docs/PROMPTS.md, and .codex/bootstrap.md. Work only inside this repository and use the documented source-of-truth order before making changes.
```

For autonomous task execution, also include:

```text
Use .codex/autonomous-runner.md and the relevant file in tasks/. Process one bounded task at a time and stop on the documented stop conditions.
```

## SAA Prompts
- "As System Architect Agent, review ADR-001 for event strategy."
- "As System Architect Agent, update CONTEXT-MAP.md for Event Info Service."

## DEA Prompts
- "As Domain Expert Agent, validate betSelection.yaml for BOX and SYSTEM bets."
- "As Domain Expert Agent, update BET-RULES.md with Place Forecast definition."

## DSA Prompts
- "As Data and Schema Agent, generate JSON schema for wallet.yaml."
- "As Data and Schema Agent, create Liquibase script for race start times."

## SDA Prompts
- "As Service Developer Agent, scaffold wallet-service with wallet.yaml schema."
- "As Service Developer Agent, implement the OnlineWageringService API saga."

## EWA Prompts
- "As Event and Workflow Agent, define Kafka topics for roll-bet events."
- "As Event and Workflow Agent, create PlantUML for roll-bet orchestration."

## QTA Prompts
- "As QA and Test Agent, generate contract tests for wallet-service."
- "As QA and Test Agent, simulate WIN and PLACE settlement."

## DOA Prompts
- "As DevOps Agent, generate a GitHub Actions pipeline for schema validation."
- "As DevOps Agent, create Kubernetes manifests for wagering-service."

## Single-Slice Prompt
```text
Use README_AI.md, AGENTS.md, CONTRIBUTING.md, docs/PROMPTS.md, and .codex/bootstrap.md. Analyze the repository, identify the best next bounded slice, and wait for approval before coding.
```

## Autonomous Runner Prompt
```text
Use README_AI.md, AGENTS.md, CONTRIBUTING.md, .codex/bootstrap.md, .codex/autonomous-runner.md, and docs/ai/codex-continuous-slice-runner-prompt.md. Execute the assigned task file from tasks/ and stop on the documented stop conditions.
```
