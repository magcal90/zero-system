# ⚡ ZERO PROJECT — VIBE CODING PROMPTS (Quick Reference)

Use these directly in IntelliJ with **Claude Code**, **Continue**, or **Codex CLI**.  
They assume the assistant can read `/docs/**` and your source tree.

---

## 🧭 1) Load Context

**Session start**
```
Load the Zero Project design context from /docs.
Follow Clean Architecture + DDD conventions.
Use design docs and ADRs to infer what to implement next.
```

**Quick reload**
```
Re-read all docs to refresh understanding before continuing coding.
Re-read all /docs and the code base to refresh understanding before continuing coding.
run codex resume 019a3aa6-70aa-76f2-98a1-1dd342178ac2

```

---

## 🧩 2) Start Vibe Coding (by module)

### 🏇 Wagering Service
```
Continue coding wagering-service based on docs/design/services/WAGERING-SERVICE.md.
Follow the design and implement the next missing class or workflow (PlaceBet Saga, Ticket issuance, RollBet handling).
```


### 🏇 Pool Service
```
Continue coding pool-service based on docs/services/POOL-SERVICE.md.
Follow the design and implement the next missing class or workflow 
```

### 💰 Wallet Service
```
Continue coding wallet-service from docs/design/services/WALLET-SERVICE.md.
Implement the next pending Kafka consumer/producer or Outbox/idempotency/DLQ logic exactly as designed.
```

### 🧾 Settlement Service
```
Continue coding settlement-service using docs/design/services/SETTLEMENT-SERVICE.md and settlement event flows.
Implement the next resulting/settlement component or event publisher called for by the design.
```

### 🧱 Common Domain
```

```

---

## 🔁 3) Session Flow

**Continue Session**
```
Continue from where we left off last session.
Re-scan the docs and code, then propose and implement the next micro-commit.
```

**Discover Missing Work**
```
Review [module-name] against its design spec.
List missing classes, ports, adapters, events, or tests still required.
Pick one small slice and implement it now.
```

**Code Implementation**
```
Implement the next missing feature from the design.
Follow layer boundaries and Protobuf/Kafka contracts.
Provide unit tests and an integration test if applicable.
```

**Generate Tests**
```
Generate tests for newly added code.
- Unit tests for domain/application logic
- Testcontainers integration tests for messaging/persistence
Use given_when_then naming.
```

**Summarize Progress**
```
Summarize today’s changes with file paths.
List remaining items and suggest the next micro-commit.
Propose a commit message.
```

---

## 🧱 4) Review & Refactor

**Code Review**
```
Review this module for consistency with design docs and ADRs.
Identify deviations from Clean Architecture. Suggest refactors.
```

**Refactor**
```
Refactor into domain/application/adapters layers.
Remove framework dependencies from domain; introduce ports for infra.
```

**ArchUnit Rules**
```
Generate ArchUnit tests enforcing layers and forbidden dependencies.
```

---

## 💾 5) Reliability & Messaging (ready-to-run prompts)

**Outbox Pattern**
```
Implement/extend Outbox pattern per design (entity, repo, publisher, scheduler).
Ensure mutation + outbox write in one transaction; publisher handles dispatch + retries.
Add integration test for exactly-once publish semantics.
```

**Idempotent Consumer**
```
Add idempotent consumer utility and apply to listeners (manual ack).
Record processed keys; skip duplicates; include TTL cleanup.
Add tests simulating duplicate delivery and DLQ on poison messages.
```

**DLQ Policy**
```
Configure DefaultErrorHandler with DeadLetterPublishingRecoverer to ${topic}.dlq.
Add headers: original-topic, partition, offset, errorMessage, stacktrace.
Provide DLQ listener and test verifying routing after max retries.
```

**Headers & Correlation**
```
Ensure all producers set headers: eventType, version, correlationId, timestamp.
Propagate correlationId across services and into MDC logs.
Add tests verifying headers exist on published messages.
```

---

## 🧪 6) Contract & Integration Tests

**Protobuf Contract Test**
```
Create contract tests for message schemas used by this service.
Assert serialize/deserialize, version compatibility, and header population.
```

**Kafka Integration Test**
```
Test publish→consume once semantics, retries, and DLQ routing using Testcontainers Kafka.
```

**End-to-End Saga Test**
```
Simulate PlaceBet happy path and rejection path per docs.
Assert resulting events and side effects (ticket issuance, wallet refund).
```

---

## ✅ 7) Micro‑Commit Loop (recommended)
1. `Load context`  
2. `Start vibe coding in [module]`  
3. `Proceed`  
4. `Generate tests`  
5. `Refactor`  
6. `Summarize progress`

> Keep commits small, cohesive, and aligned with the docs.
