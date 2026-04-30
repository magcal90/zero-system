# Zero Project

[![Build Status](https://img.shields.io/badge/build-passing-brightgreen)](#)
[![License](https://img.shields.io/badge/license-proprietary-lightgrey)](#)
[![Docs](https://img.shields.io/badge/docs-available-blue)](docs/README.md)
[![Coverage](https://img.shields.io/badge/coverage-80%25-yellowgreen)](#)

---

## Overview

The **Zero Project** is a **specification-driven horse racing betting system** built on:

- **Domain-Driven Design (DDD)**
- **Clean/Hexagonal Architecture**
- **Spring Boot + Maven microservices**
- **Event-driven workflows with Kafka**
- **Contract-driven governance**
- **AI-assisted engineering with Codex agents and reusable skills**

---

## Repository Layout

```text
zero-system/
├── AGENTS.md
├── CONTRIBUTING.md
├── README.md
├── Makefile
├── .agents/
│   └── skills/
│       ├── arch-guard-001/
│       │   └── SKILL.md
│       ├── change-plan-001/
│       │   └── SKILL.md
│       ├── ref-proto-001/
│       │   └── SKILL.md
│       └── four-principles-001/
│           └── SKILL.md
├── .codex/
│   ├── agents/
│   │   ├── architect.toml
│   │   ├── docs.toml
│   │   ├── implementation.toml
│   │   ├── integration.toml
│   │   └── messaging.toml
│   ├── autonomous-runner.md
│   ├── bootstrap.md
│   ├── config.toml
│   ├── prompt.md
│   └── README.md
├── docs/
│   ├── AGENTS.md
│   ├── PROMPTS.md
│   ├── TASKS.md
│   ├── README.md
│   ├── TOC.md
│   ├── SPEC-INDEX.md
│   ├── SPEC-FLOW.md
│   ├── SHIELDS.md
│   └── diagrams/
│       ├── spec-flow.mmd
│       ├── spec-flow.puml
│       └── agents-collaboration.puml
```

---

## AI / Codex Agent Setup

The repository uses a layered agent setup:

| Location | Purpose |
|---|---|
| `AGENTS.md` | Always-on repository instructions for Codex and AI coding agents |
| `.agents/skills/` | Reusable skills, checklists, and execution workflows |
| `.codex/agents/` | Execution-oriented subagents for architecture, docs, implementation, integration, and messaging |
| `.codex/bootstrap.md` | Startup context for Codex sessions |
| `.codex/prompt.md` | Project-level prompting guidance |
| `docs/PROMPTS.md` | Documentation and task prompts for repeatable project work |

### Agent Role Model

The conceptual project roles are defined in `AGENTS.md` and `docs/AGENTS.md`:

- SAA - System Architect Agent
- DEA - Domain Expert Agent
- DSA - Data and Schema Agent
- SDA - Service Developer Agent
- EWA - Event and Workflow Agent
- QTA - QA and Test Agent
- DOA - DevOps Agent

For Codex execution, these conceptual roles may be grouped into project-scoped subagents under `.codex/agents/`:

- `architect`
- `implementation`
- `docs`
- `messaging`
- `integration`

### Engineering Discipline Skill

The repository includes the Four Principles Engineering Discipline skill:

```text
.agents/skills/four-principles-001/SKILL.md
```

This skill enforces:

1. **Think Before Coding** - surface assumptions, ambiguity, and tradeoffs before changing code.
2. **Simplicity First** - implement the smallest correct solution; avoid speculative abstractions.
3. **Surgical Changes** - touch only files and lines directly required by the task.
4. **Goal-Driven Execution** - define success criteria and verify with tests, builds, or repo scripts.

These principles apply to implementation, debugging, refactoring, documentation, test, architecture, contract, and migration work.

---

## Module Taxonomy

Layered service modules use this naming:

- `*-api`
- `*-usecase`
- `*-domain-core`
- `*-persistence-adapter`
- `*-messaging-adapter`
- `*-boot`

See `docs/architecture/MODULE-RENAMING.md` for the canonical rename map.

Do not introduce legacy names for new modules:

- `*-application`
- `*-application-service`
- `*-dataaccess`
- `*-messaging`

---

## Docker Demo

- `make docker-build` compiles all runnable services into container images.
- `make docker-up` launches Postgres, Kafka, Kafka UI, Kafka Connect, and the Spring Boot services exposed on ports 8081-8086.
- `make docker-down` stops the stack; data persists in the `zero-postgres-data` volume.
- See [docs/deployment/docker-demo.md](docs/deployment/docker-demo.md) for registry publishing and cloud demo steps.

---

## CI/CD Workflows

GitHub Actions is split into fast PR checks and heavier post-merge/runtime proofs:

- `PR Guardrails` (`.github/workflows/pr-guardrails.yml`)
- `Module Verification` (`.github/workflows/module-verification.yml`)
- `Main Runtime Proof` (`.github/workflows/main-runtime-proof.yml`)
- `Nightly System Proof` (`.github/workflows/nightly-system-proof.yml`)
- `Release Readiness` (`.github/workflows/release-readiness.yml`)

See [docs/devops/GITHUB-ACTIONS-BLUEPRINT.md](docs/devops/GITHUB-ACTIONS-BLUEPRINT.md) for trigger rules, required checks, and diagnostics artifact behavior.

Operational checklist:

- [docs/devops/CI-CHECKS-RUNBOOK.md](docs/devops/CI-CHECKS-RUNBOOK.md)

---

## Specification-Driven Development

Follow **spec-first** development:

1. Update `.md`, `.yaml`, `.puml`, OpenAPI, JSON Schema, or event contract files before code when behaviour or interfaces change.
2. Keep service contracts, event catalog entries, diagrams, and ADRs aligned with implementation.
3. Use repository scripts to verify documentation and contract consistency.
4. Treat executable documentation checks as part of the development workflow.

When behaviour changes:

- Update ADRs if architecture changes.
- Update OpenAPI specs if endpoints change.
- Update event catalog and schemas if events change.
- Update diagrams if workflows change.
- Update tests to prove the new behaviour.

---

## Verification

Before claiming completion, prefer the narrowest meaningful verification first:

1. Targeted unit test
2. Affected module test
3. Contract or event governance check
4. Integration test, if relevant
5. Full build, if practical

Common documentation hygiene checks:

```bash
git ls-files '*.md' | xargs scripts/trim_md_trailing_ws.sh --check
python3 scripts/lint_docs.py
```

Use available repo scripts when applicable.

---

## Contribution Guidelines

- Follow **spec-first**: update `.md`, `.yaml`, `.puml`, OpenAPI, JSON Schema, or event contracts before code when required.
- Use **AGENTS.md**, `.agents/skills/`, `.codex/agents/`, and `docs/PROMPTS.md` with Codex.
- Check **docs/TASKS.md** for recurring responsibilities.
- Follow [docs/CONVENTIONS.md](docs/CONVENTIONS.md).
- Apply the Four Principles before making code changes:
    - Think Before Coding
    - Simplicity First
    - Surgical Changes
    - Goal-Driven Execution
- Do not claim verification was completed unless the command was actually run.

See [CONTRIBUTING.md](CONTRIBUTING.md) for full details.
