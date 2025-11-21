1# 🧠 ZERO PROJECT — VIBE CODING GUIDE

## 🎯 Purpose
**Vibe coding** is the flow state where your AI coding partner (Claude Code, OpenAI Codex CLI, or DeepSeek via Continue) *reads your design docs and just codes the next logical piece*.  
You don’t micromanage tasks — the **docs are the source of truth**.

Every implementation decision, class, or test comes from what’s already written in:
```
docs/
  adr/
  design/
    services/
      WAGERING-SERVICE.md
      WALLET-SERVICE.md
      SETTLEMENT-SERVICE.md
      EVENT-SERVICE.md
      EVENT-INFO-SERVICE.md
    events/
    flows/
  schemas/
  TOC.md
```
Keep these up to date; the agent treats them as the product owner.

---

## 🧩 Concept
Each Zero Project module — *wagering-service, wallet-service, settlement-service, event-service, event-info-service, wallet-service*, etc. — has a design spec.  
Vibe coding means the AI reads those docs, understands the architecture and contracts (Kafka topics, Protobuf messages, ports/ adapters), and decides **what’s missing next** to implement in the source tree.

You stay in review mode — approving, refining, and merging PR‑sized micro‑commits.

---

## ⚙️ Setup Prerequisites
**Required**
- IntelliJ IDEA (Ultimate recommended)
- One AI integration:
  - **Claude Code** (JetBrains plugin), or
  - **Continue** (routes to Anthropic/OpenAI/Local Ollama), or
  - **JetBrains AI Assistant**
- Project structure with:
  - `/docs` (all design specs + ADRs + schemas)
  - `/common-domain`, `/common-proto`, `/wagering-service`, `/wallet-service`, `/settlement-service`, etc.

**Optional**
- Local **Ollama + DeepSeek** model for offline coding
- **Kafka** & **Postgres** via docker‑compose or **Testcontainers**
- `Makefile` or `scripts/dev.sh` for build/test shortcuts

> Tip: In Continue, add `"context.include": ["docs/**/*.md", "common-proto/**/*.proto", "*/src/**"]` so the assistant always sees your specs and code.

---

## 🚀 Daily Flow (1–2 Hours Per Session)
| Step | What You Say | What the AI Does |
|------|---------------|------------------|
| 🧭 1 | “Load the Zero Project docs context.” | Reads architecture, ADRs, schemas. |
| 🧩 2 | “Start vibe coding in **[module]**.” | Picks a missing feature/class based on the doc. |
| ⚒️ 3 | “Proceed.” | Generates domain, adapter, and tests. |
| 🔁 4 | “Next micro‑commit.” | Moves to the next logical slice. |
| 🧪 5 | “Write integration test.” | Adds Testcontainers tests. |
| ✅ 6 | “Refactor per Clean Architecture.” | Enforces layers/ports. |
| 🧾 7 | “Stop and summarize progress.” | Lists completed + next steps. |

---

## 🧭 Master Context Prompt (Use Once Per Session)
```
You are my coding partner for the Zero Project — a Spring Boot + Kafka + DDD system following Clean Architecture and Hexagonal Architecture.
You have full access to the /docs folder.

Use the design documents, ADRs, event flows, and schemas to infer what needs implementation in each module.
Do NOT ask me what to code; decide autonomously based on the design.
Conventions:
- Layers: domain-core, application-service, adapters/web, adapters/messaging, adapters/persistence
- Messaging: Kafka + Protobuf contracts in common-proto, with headers {eventType, version, correlationId, timestamp}
- Reliability: Outbox pattern for publishing, idempotent consumers with manual acks and DLQ
- Sagas: Wagering↔Wallet↔Pool (PlaceBet), Settlement→Orchestrator (RollBet)
- Persistence: JPA + Flyway (Postgres)
- Testing: JUnit 5 + Testcontainers
Always propose the next smallest, meaningful micro-commit (≤1 hour of coding) that moves the module forward, then implement it with compilable code and tests.
```

---

## 🧩 Module Entry Prompts

### 🏇 WAGERING-SERVICEprocee
```
Continue coding the wagering-service based on docs/design/services/WAGERING-SERVICE.md.
Follow the PlaceBet, Ticket, and RollBet sections. Implement the next missing class or test per design without asking me to choose.
```

### 💰 WALLET-SERVICE
```
Continue coding the wallet-service using docs/design/services/WALLET-SERVICE.md.
Implement the next pending consumer/producer or Outbox logic (DLQ/idempotency) exactly as the design specifies.
```

### 🧾 SETTLEMENT-SERVICE
```
Continue coding the settlement-service using docs/design/services/SETTLEMENT-SERVICE.md and docs/design/flows/settlement-event-flow.md.
Implement the next resulting/settlement component or event publisher the docs call for.
```

### 🧱 COMMON-DOMAIN
```
Work on common-domain according to docs/schemas and common-proto contracts.
Implement missing shared value objects, typed identifiers, headers, and messaging utilities as specified.
```

---

## 🔁 Session Prompts (Looping Flow)

**Continue Session**
```
Continue from where we left off yesterday.
Re-scan the docs and code, then propose and implement the next micro-commit.
```

**Discover Missing Work**
```
Review [module-name] against its design spec.
List missing classes, ports, adapters, events, or tests needed to satisfy the design.
Pick one small slice and implement it now.
```

**Code Implementation**
```
Implement the next missing feature from the design.
Follow Clean Architecture boundaries, ports for infra, and Protobuf/Kafka contracts.
Write unit tests and an integration test if applicable.
```

**Generate Tests**
```
Generate tests for the newly added code.
- Unit tests for domain/application logic
- Testcontainers integration tests for messaging/persistence
Use clear given_when_then names.
```

**Summarize Progress**
```
Summarize today’s changes with file paths.
List what remains for this module and suggest the next micro-commit.
Propose a commit message.
```

---

## 🧰 Example Micro‑Commit Cycle
| Session | Module | AI Proposal | Output |
|--------:|--------|-------------|--------|
| Day 1 | wallet | Implement WalletDebitRequested consumer | Consumer + manual ack + DLQ test |
| Day 2 | wagering | Implement BetCalculator expansion | Calculator + unit tests |
| Day 3 | settlement | Add DividendCalculator | Calculator + tests (rounding rules) |
| Day 4 | common | Add Money/EventHeader | Value objects + tests |
| Day 5 | wagering | Implement TicketIssuer + Outbox | Code + integration test |

---

## 🧱 Architecture Guardrails to Enforce
1. **Domain** has NO Spring/JPA/Kafka imports. Pure entities/value objects + domain services.
2. **Application** orchestrates domain and ports. No framework code.
3. **Adapters** integrate with Kafka, JPA, REST.
4. **Outbox + Idempotency** mandatory for external events.
5. **Protobuf**: bump `version` on breaking changes, keep compatibility tests.
6. **Tests**: at least one integration test per service per major event flow.
7. **Docs as truth**: when code diverges, update docs or refactor code to comply.

---

## 💡 Tips for Smooth Vibes
- If the AI hesitates: “Use the design doc as your guide — decide the next feature yourself.”
- When you add/change ADRs/schemas: “Re-read the docs to refresh understanding.”
- Aim for **one coherent micro-commit per session** (30–60 min).

---

## 🧭 Codex CLI Example
```
codex "Continue coding based on docs/design/services/WAGERING-SERVICE.md. 
Follow the PlaceBet Saga section and implement the next missing piece with tests."
```

---

## 📘 End‑of‑Day Ritual
1. Ask for a summary + next steps.
2. Review diffs in Git.
3. Commit:  
   `git add . && git commit -m "feat(wagering): implement BetCalculator expansion + tests"`

---

## ✅ Goal
With detailed design docs and this workflow:
- The AI **implements autonomously**, like a developer following the blueprint.
- You stay focused on **review, testing, and higher‑level design**.
- Each day yields **one clean, testable micro‑commit** aligned with DDD & ADRs.

> **In short:** The **docs are the product owner**. The AI listens — and codes.
