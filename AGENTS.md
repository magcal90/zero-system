# AGENTS.md

## Overview
Defines AI agents and human roles.
Includes RACI, Mermaid interaction flow, and documentation ownership.

---

## Roles
- SAA - System Architect Agent
- DEA - Domain Expert Agent
- DSA - Data and Schema Agent
- SDA - Service Developer Agent
- EWA - Event and Workflow Agent
- QTA - QA and Test Agent
- DOA - DevOps Agent

---

## Design Workspace
Each agent owns a curated corner of `docs/design` so implementation starts from the right blueprint.

| Agent | Focus Areas |
|-------|-------------|
| SAA | `docs/design/architecture/`, `docs/design/diagrams/architecture/` |
| DEA | `docs/design/domain/`, `docs/design/domain/rules/`, `docs/design/domain/usecases/`, `docs/design/diagrams/domain/` |
| DSA | `docs/design/data/`, `docs/design/diagrams/data/`, `docs/schemas/` |
| SDA | `docs/design/services/`, `docs/design/diagrams/services/`, `docs/specs/openapi/` |
| EWA | `docs/design/events/`, `docs/design/events/flows/`, `docs/design/events/sagas/`, `docs/design/diagrams/events/`, `docs/contracts/events/` |
| QTA | `docs/design/qa/`, `docs/tests/` |
| DOA | `docs/deployment/`, `docs/design/shared/` |

Shared diagrams live under `docs/design/diagrams/shared/` and collaboration aids under `docs/design/shared/prompts/`.

---

## Interaction Flow (Mermaid)

```mermaid
sequenceDiagram
    participant DEA
    participant DSA
    participant SAA
    participant SDA
    participant EWA
    participant QTA
    participant DOA

    DEA->>DSA: Define rules (YAML/MD)
    DSA->>SAA: Validate architecture and schemas
    SAA->>SDA: Service and API design handoff
    SDA->>EWA: Request event contracts
    EWA->>DSA: Align schema and envelope versions
    EWA->>SDA: Provide saga and choreography flow
    SDA->>QTA: Deliver implementation
    QTA->>DEA: Clarify rule test coverage
    SDA->>DOA: Submit build artifacts
    DOA->>QTA: Deploy to test stage
    DOA->>SAA: Feed infra constraints back
    QTA->>DEA: Confirm acceptance
```

---

## RACI (Compact)

| Task | SAA | DEA | DSA | SDA | EWA | QTA | DOA |
|------|-----|-----|-----|-----|-----|-----|-----|
| Rules and glossary | C | R/A | C | I | I | C | I |
| Architecture | R/A | C | C | I | C | I | C |
| Schemas | C | C | R/A | C | C | I | I |
| Services and APIs | C | C | C | R/A | C | C | I |
| Kafka and sagas | C | C | C | C | R/A | C | I |
| ADRs | R/A | C | C | C | C | I | I |
| Tests | C | C | C | C | C | R/A | I |
| CI/CD | C | I | I | C | I | C | R/A |
| Monitoring | C | I | I | I | I | C | R/A |

---

## Documentation Ownership Matrix

| Artifact | Primary | Support |
|---------|---------|---------|
| `README_AI.md` | SAA | DOA |
| `SKILL.md` | SAA | QTA |
| `docs/adr/` | SAA | DEA, DSA |
| `docs/specs/openapi/` | SDA | QTA |
| `docs/contracts/events/` | EWA | DSA, QTA |

---

## Change Protocol
1. Start from source docs in `docs/` before implementation.
2. Update API spec and event contract docs in the same change when interfaces change.
3. Add or revise ADR when architectural behavior changes.
4. Keep topic naming and versioning aligned with ADR-010.
5. Run documentation lint/check scripts before merge when available.


## AI GUARDRAILS

This repository follows:

- Clean Architecture
- Hexagonal Architecture
- Domain-Driven Design
- Event-Driven Microservices
- Outbox + Debezium CDC
- Contract-Driven Governance
- Executable Documentation

### Architecture Rules

- Respect bounded context ownership.
- No cross-service domain leakage.
- Domain layer must not depend on infrastructure.
- Events must follow canonical topic naming and envelope rules.
- Saga orchestration must not be hidden inside domain services.

### Documentation Rules

When behavior changes:
- Update ADR if architectural.
- Update event catalog if event changed.
- Update OpenAPI if endpoint changed.
- Update diagrams if workflow changed.

### Verification Rules

Before claiming completion:
- Build affected modules.
- Run architecture tests.
- Run contract/event governance checks.
- Use repo scripts when available.
- For Markdown hygiene regressions, run:
  - `git ls-files '*.md' | xargs scripts/trim_md_trailing_ws.sh --check`
  - `python3 scripts/lint_docs.py`

### Subagent Usage Guidance

Use multi-agent mode when:
- Multiple services are affected
- Event contracts change
- Saga flow changes
- Settlement rules change
- CDC / messaging involved

Use single agent when:
- Local bug fix
- Small refactor
- Minor test change

## Execution Mapping

This file defines the full conceptual role model for the Zero Project.

For Codex multi-agent execution, these conceptual roles may be grouped into a smaller set of project-scoped subagents under `.codex/agents/`:

- architect
- implementation
- docs
- messaging
- integration

These subagents are execution-oriented and may consolidate responsibilities from multiple conceptual roles above.

Skills under `.agents/skills/` provide repeatable workflows and checklists that subagents may use.


## Spring Boot 4 Blueprint

Canonical reference:
- `docs/architecture/platform/ZERO-SPRING-BOOT-4-BLUEPRINT.md`
- Transitional taxonomy reference:
  - `docs/architecture/platform/COMMON-TAXONOMY-ALIGNMENT.md`

For any task involving Spring Boot 4 migration, platform modules, starter modules, service boot modules, dependency alignment, observability, configuration conventions, HTTP client standardization, or runtime wiring:

1. Read the blueprint first.
2. If multiple modules are affected, create or update:
    - `docs/plans/SPRING-BOOT-4-MIGRATION-PLAN.md`
3. Break work into small, reviewable slices.
4. Implement one approved slice at a time unless explicitly instructed otherwise.
5. After each slice, update the migration plan with changes, risks, verification results, and next steps.

Constraints:
- Preserve Clean/Hexagonal/DDD boundaries.
- Keep domain modules framework-light.
- Do not move business rules into controllers or adapters.
- Prefer shared platform modules/starters over duplicated configuration.
- Keep API, messaging, persistence, and domain models separated.

Planning deliverables:
- affected modules/services
- slice plan with dependencies, acceptance criteria, and verification commands
- recommended first slice

Implementation deliverables:
- minimal scoped changes
- updated migration plan
- summary of touched modules, verification run, and remaining work


## Architecture enforcement
Before changing module boundaries, starters, ArchUnit rules, or Maven Enforcer rules, read:
- docs/architecture/ARCHITECTURE-ENFORCEMENT-BLUEPRINT.md

For multi-step architecture refactors, plan first, then implement in slices.

Guardrail:
- Do not place Java source packages under `.../out/...` (for example `application.port.out`) because repository `.gitignore` includes `out/`, which can silently exclude source files from commits and break CI.

## Module naming taxonomy
Current module naming standard:
- `*-api`
- `*-usecase`
- `*-domain-core`
- `*-persistence-adapter`
- `*-messaging-adapter`
- `*-boot`

Do not introduce legacy names (`*-application`, `*-application-service`, `*-dataaccess`, `*-messaging`) for new modules.
Canonical rename map: `docs/architecture/MODULE-RENAMING.md`.
