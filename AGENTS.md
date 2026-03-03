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


