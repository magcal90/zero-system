# CONTRIBUTING.md

## Overview
Welcome to the **Zero Project**.  
This repo uses **specification-driven development**, supported by Codex agents and human contributors.

---

## Workflow

1. **Start with Specification** → update docs (`.md`, `.yaml`, `.puml`) first.  
2. **Select Agent Role** → see [docs/AGENTS.md](docs/AGENTS.md).  
3. **Formulate Prompt** → use templates in [docs/PROMPTS.md](docs/PROMPTS.md).  
4. **Check Tasks** → see [docs/TASKS.md](docs/TASKS.md).  
5. **Submit Contribution** → follow Maven structure, docs in `/docs`, tests aligned with tasks.

---

## Style & Conventions
- Immutability for aggregates.  
- Spec-first workflow.  
- Kafka event-driven integration.  
- Consistent naming per [docs/CONVENTIONS.md](docs/CONVENTIONS.md).

---

## Example Flow
1. DEA updates rules/schema.  
2. DSA validates schema.  
3. SAA reviews ADR.  
4. SDA implements service.  
5. EWA defines events.  
6. QTA tests.  
7. DOA deploys.

---

## Summary
- [docs/AGENTS.md](docs/AGENTS.md) → Who  
- [docs/PROMPTS.md](docs/PROMPTS.md) → How  
- [docs/TASKS.md](docs/TASKS.md) → What  
