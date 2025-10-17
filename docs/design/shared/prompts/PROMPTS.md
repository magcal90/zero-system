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
- Events: /schemas/events/*.json
- Context: /docs/architecture/context.md
Ensure output follows /docs/CONVENTIONS.md.
```

### b) Generate Tests
```
Generate <language> tests for <service/use case>.
Validate against:
- bet-rules.yaml (business logic)
- event-schema.md (event contracts)
Use test strategy from TEST-STRATEGY.md.
```

### c) Generate Documentation
```
Create/update documentation for <feature>.
Base on:
- ADRs in /docs/adr/
- Domain terms in DOMAIN-GLOSSARY.md
- Event schemas in /schemas/events/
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
  Generate Java Spring Boot controller and gRPC client for Place Bet.
  REST: Terminal → Wagering
  gRPC: Wagering → Wallet, Pool
  Kafka: Publish BetPlaced on bet.events
  Validate against event-schema.md
  ```

### Settlement Workflow
- **Spec**: `settle-seq.md`, `rounding-rules.yaml`  
- **Prompt**:  
  ```
  Generate Settlement Service logic.
  gRPC: Pool → Settlement (dividends)
  gRPC: Wallet → Settlement (credits)
  Kafka: Publish SettlementCompleted on settlement.events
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
- [event-schema.md](../architecture/event-schema.md) – event payloads  
- [CONVENTIONS.md](CONVENTIONS.md) – naming/style rules  
- [TEST-STRATEGY.md](TEST-STRATEGY.md) – testing guidance  
- [ADRs](../adr/) – decision history  

---
