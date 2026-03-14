# AI Prompts & Usage Guidelines

This document defines the **prompting conventions** for using AI tools in the Zero Project.  
It ensures that specifications (`.md`, `.yaml`, `.json`) drive the design, and generated artifacts are consistent.

---

## 1. Principles
- **Specification-Driven** → AI must always consult YAML/MD specs before generating code.  
- **Separation of Concerns** → YAML holds parameters, MD holds explanations.  
- **Traceability** → Every AI-generated artifact must reference the spec it came from.  
- **Idempotency** → Running the same prompt twice yields equivalent outputs.  

---

## 2. Prompt Patterns

### a) Generate Code
```
Generate <language> code for <service/use case> using:
- Rules: /docs/rules/bet-rules.yaml
- Events: /docs/contracts/events/*.yaml and /docs/contracts/events/event-catalog.yaml
- Event catalog: /docs/contracts/events/event-catalog.yaml
- Governance: /docs/contracts/events/EVENT-GOVERNANCE.md
- Context: /docs/design/architecture/CONTEXT-MAP.md
Ensure output follows /docs/GOVERNANCE.md.
```

### b) Generate Tests
```
Generate <language> tests for <service/use case>.
Validate against:
- bet-rules.yaml (business logic)
- event-catalog.yaml + JSON event contract docs
Use test strategy from TEST-STRATEGY.md.
```

### c) Generate Documentation
```
Create/update documentation for <feature>.
Base on:
- ADRs in /docs/adr/
- Domain terms in DOMAIN-GLOSSARY.md
- Event contracts in /docs/contracts/events/
```

### d) Generate Diagrams
```
Generate PlantUML sequence/state/ER diagram for <workflow>.
Use:
- Sequence flows from placebet-seq.md / settle-seq.md
- State transitions from race-state.md
- Event flows from event-flow.md
```

---

## 3. Use Case Examples

### Place Bet Workflow
- **Spec**: `bet-rules.yaml`, `placebet-seq.md`  
- **Prompt**:  
  ```
  Generate Java Spring Boot controller and wagering decision-boundary API for Place Bet.
  REST/gRPC: Channel → Wagering only when the caller needs an immediate accept/reject answer.
  Kafka: Publish BetPlaced on zero.wagering.evt.v1 and propagate downstream state asynchronously.
  Validate against event-catalog.yaml and the governed event envelope.
  ```

### Settlement Workflow
- **Spec**: `settle-seq.md`, `rounding-rules.yaml`  
- **Prompt**:  
  ```
  Generate Settlement Service logic.
  Consume pool and result events asynchronously.
  Publish SettlementCompleted on zero.settlement.evt.v1
  Apply rounding rules from rounding-rules.yaml
  ```

---

## 4. Guardrails
- **Never guess** → if spec is unclear, AI must ask for clarification.  
- **Spec over memory** → always prefer written rules (YAML/MD) over assumptions.  
- **Explicit outputs** → code must show imports, class names, and package paths.  
- **No hidden logic** → every rule (e.g., refunds, dead heats) must trace back to `bet-rules.md`.  

---

## 5. References
- [bet-rules.yaml](../rules/bet-rules.yaml) – betting parameters  
- [EVENT-GOVERNANCE.md](../../../contracts/events/EVENT-GOVERNANCE.md) – event governance
- [event-catalog.yaml](../../../contracts/events/event-catalog.yaml) – active contracts
- [GOVERNANCE.md](../../../GOVERNANCE.md) – documentation governance
- [TEST-STRATEGY.md](TEST-STRATEGY.md) – testing guidance  
- [ADRs](../adr/) – decision history  

---
