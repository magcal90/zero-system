# AGENTS.md

## Overview
Defines AI agents and human roles.  
Includes RACI, PlantUML & Mermaid flows.

---

## Roles
- SAA — System Architect Agent  
- DEA — Domain Expert Agent  
- DSA — Data & Schema Agent  
- SDA — Service Developer Agent  
- EWA — Event & Workflow Agent  
- QTA — QA & Test Agent  
- DOA — DevOps Agent  

---

## Design Workspace
Each agent owns a curated corner of `docs/design` so implementation work starts from the right blueprint.

| Agent | Focus Areas |
|-------|-------------|
| SAA | `docs/design/architecture/`, `docs/design/diagrams/architecture/` |
| DEA | `docs/design/domain/`, `docs/design/domain/rules/`, `docs/design/domain/usecases/`, `docs/design/diagrams/domain/` |
| DSA | `docs/design/data/`, `docs/design/diagrams/data/` |
| SDA | `docs/design/services/`, `docs/design/diagrams/services/` |
| EWA | `docs/design/events/`, `docs/design/events/flows/`, `docs/design/events/sagas/`, `docs/design/diagrams/events/` |
| QTA | `docs/design/qa/` |
| DOA | `docs/deployment/`, `docs/design/shared/` (conventions & prompts) |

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
    DSA->>SAA: Validate architecture
    SAA->>SDA: Service design
    SDA->>EWA: Request event contracts
    EWA->>DSA: Align schemas
    EWA->>SDA: Provide saga flow
    SDA->>QTA: Deliver implementation
    QTA->>DEA: Clarify rule tests
    SDA->>DOA: Submit build
    DOA->>QTA: Deploy to test
    DOA->>SAA: Infra considerations
    QTA->>DEA: Confirm acceptance
```

---

## RACI (Compact)

| Task | SAA | DEA | DSA | SDA | EWA | QTA | DOA |
|------|-----|-----|-----|-----|-----|-----|-----|
| Rules/glossary | C | R/A | C | I | I | C | I |
| Architecture | R/A | C | C | I | C | I | C |
| Schemas | C | C | R/A | C | C | I | I |
| Services | C | C | C | R/A | C | C | I |
| Kafka/sagas | C | C | C | C | R/A | C | I |
| ADRs | R/A | C | C | C | C | I | I |
| Tests | C | C | C | C | C | R/A | I |
| CI/CD | C | I | I | C | I | C | R/A |
| Monitoring | C | I | I | I | I | C | R/A |
