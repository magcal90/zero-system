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

---

## Repository Layout

```
zero-project/
├── CONTRIBUTING.md
├── README.md
├── Makefile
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
│       ├── agents-collaboration.puml
```

## Module Taxonomy

Layered service modules use this naming:
- `*-api`
- `*-usecase`
- `*-domain-core`
- `*-persistence-adapter`
- `*-messaging-adapter`
- `*-boot`

See `docs/architecture/MODULE-RENAMING.md` for the canonical rename map.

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
Operational checklist: [docs/devops/CI-CHECKS-RUNBOOK.md](docs/devops/CI-CHECKS-RUNBOOK.md).

---

## Contribution Guidelines

- Follow **spec-first**: update `.md` / `.yaml` / `.puml` before code.
- Use **AGENTS.md + docs/PROMPTS.md** with Codex.
- Check **docs/TASKS.md** for recurring responsibilities.
- Follow [docs/CONVENTIONS.md](docs/CONVENTIONS.md).

See [CONTRIBUTING.md](CONTRIBUTING.md) for full details.
