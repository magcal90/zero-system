# 🧠 ZERO PROJECT — HANDS-ON LEARNING ROADMAP

> **Goal:** Equip yourself to build and run the Zero Project microservices hands-on after work — with Codex assistance, one focused micro-commit per evening.

---

## 1. Learning and Implementation Phases (Evening Plan)

| Phase | Focus | Key Outcome | Duration |
|-------|--------|--------------|-----------|
| **Phase 1** | Infrastructure Setup | Docker-based Postgres + Kafka stack running locally | Week 1 |
| **Phase 2** | Core Stack Familiarity | Comfort with Spring Boot 3, Kafka, Flyway, and gRPC | Weeks 2-3 |
| **Phase 3** | Shared Foundations | Kafka / Outbox / OTel / Security starters ready | Week 4 |
| **Phase 4** | Wallet Service | End-to-end Kafka-driven wallet read/write + DLQ | Weeks 5-6 |
| **Phase 5** | Wagering → Pool → Settlement | Complete inter-service flow | Ongoing |

---

## 2. Suggested Weekly Schedule

> 💡 _Each evening = 1–1.5 hrs_.  Do one concrete action → commit → push.

### **Week 1 – Environment Bootstrapping**
- ✅ Install Docker Desktop + WSL2, Java 17+, Maven 3.9+
- ✅ Bring up `infra/docker-compose.yml` (`docker compose up -d`)
- ✅ Verify Postgres, Kafka, Schema Registry, Kafdrop at `http://localhost:9000`
- ✅ Generate initial DB schema using Flyway
- ✅ Connect from IntelliJ run profile (`SPRING_PROFILES_ACTIVE=local`)

### **Week 2 – Spring Boot & Persistence**
- Day 1 – Create a small Spring Boot REST + JPA project (`HelloWalletController`).
- Day 2 – Add `Wallet` entity, repository, service layer.
- Day 3 – Integrate Flyway migration (`V001__wallet_schema.sql`).
- Day 4 – Write unit tests with H2 in-memory DB.
- Day 5 – Run full build: `mvn verify`.

### **Week 3 – Kafka & Outbox**
- Day 1 – Publish and consume simple message on local topic.
- Day 2 – Implement `OutboxEvent` entity and relay scheduler.
- Day 3 – Configure retry/backoff + DLQ using `DefaultErrorHandler`.
- Day 4 – Connect Schema Registry, register event schemas.
- Day 5 – Inspect messages in Kafdrop UI.

### **Week 4 – Shared Starters**
- Build reusable modules:
    - `infrastructure/kafka` → config + error handling
    - `infrastructure/logging-monitoring` → JSON logs + trace IDs
    - `infrastructure/security` → JWT/mTLS stub
- Verify by adding starter dependencies to one microservice.

### **Weeks 5–6 – Wallet Service Implementation**
- Refactor REST endpoints to read-only.
- Add `/transactions` history + pagination.
- Wire Kafka consumers for debit/credit events.
- Implement DLQ + backoff + idempotency.
- Test end-to-end with Docker Kafka/Postgres.

### **Weeks 7–8 – Wagering + Pool Integration**
- Implement bet combination expansion logic.
- Add saga refund path integration tests.
- Connect Pool → Settlement event flow.

---

## 3. Daily Micro-Commit Routine

| Step | Action | Example |
|------|---------|----------|
| **1** | Read related doc before coding | e.g. `docs/services/WALLET-SERVICE.md` |
| **2** | Craft a Codex prompt (below) | Start with a focused one-liner |
| **3** | Review generated code, run tests | `mvn verify` |
| **4** | Commit with clear message | `git commit -m "feat(wallet): add DLQ backoff config"` |
| **5** | Log progress | Append note to `PROGRESS.md` |

---

## 4. Codex Prompt Library (One-Liner Tasks)

> ⚙️ Use these in the Codex CLI or IntelliJ AI Chat to get targeted code generations.

### 🧱 Infrastructure & Setup
- “Create a Docker Compose file for Postgres, Kafka, and Schema Registry per ADR-010.”
- “Write Flyway migration V001 for wallet / wallet_transaction / outbox tables.”
- “Generate a bash script to create Kafka topics from `docs/events/topics.md`.”

### ☕ Spring Boot Fundamentals
- “Create a simple REST controller exposing `/health` and `/wallets/{id}`.”
- “Add JPA repository and service layer for the Wallet entity.”
- “Configure Flyway with PostgreSQL using environment variables from `.env`.”

### 📨 Kafka Integration
- “Add Kafka producer bean to publish WalletDebitRequested events.”
- “Add Kafka consumer with exponential backoff and DLQ configuration.”
- “Implement OutboxRelayScheduler that publishes NEW → PUBLISHED events transactionally.”

### 💾 Persistence & Idempotency
- “Add unique constraint on wallet_transaction.request_id to ensure idempotency.”
- “Implement OutboxEventRepository with findByStatus and markPublished methods.”

### 🔁 Saga & Workflow
- “Implement a SagaState entity for wallet-wagering refund flow.”
- “Simulate wallet debit failure and refund compensation event emission.”

### 🔍 Observability & Security
- “Add structured JSON logging with traceId and spanId using Logback.”
- “Add minimal JWT filter stub per ADR-013.”

### 🧠 Testing
- “Write unit test for WalletService debit logic with insufficient funds.”
- “Add integration test for wallet DLQ flow using Testcontainers.”
- “Generate contract test verifying event schema matches registry.”

---

## 5. Verification Checklist Before Coding Each Service

| Area | Check |
|------|-------|
| 🐘 **Database** | `docker exec -it zero-postgres psql -U zero zerodb` works |
| 🪶 **Flyway** | `mvn -pl wallet-service flyway:info` shows applied migration |
| 🪗 **Kafka** | Message appears in `wallet.events` topic via Kafdrop |
| 🧩 **Schema Registry** | Registered subjects visible at `:8081/subjects` |
| 🧰 **IntelliJ Run** | Local profile starts and connects to Kafka/Postgres |
| 🤖 **Codex Context** | `codex "Explain wallet-service design goals"` returns correct doc |

---

## 6. Example 10-Day Micro-Commit Plan

| Day | Task | Codex Prompt |
|-----|------|--------------|
| 1 | Initialize infra folder | “Generate docker-compose.yml and kafka-topics.sh per ADR-010.” |
| 2 | Add Flyway wallet schema | “Create V001__wallet_schema.sql for wallet and transaction tables.” |
| 3 | Add Wallet entity + repository | “Generate JPA entity for wallet with balance and currency fields.” |
| 4 | Add WalletTransaction entity | “Add JPA entity + repository for wallet_transaction.” |
| 5 | Add REST GET `/wallets/{id}` | “Implement read-only WalletRestController with findById endpoint.” |
| 6 | Add `/wallets/{id}/transactions` | “Implement paginated transaction history endpoint.” |
| 7 | Add Kafka producer | “Publish WalletTransactionFailed events with retry/backoff.” |
| 8 | Add consumer error handler | “Implement DefaultErrorHandler and DLQ topic per ADR-014.” |
| 9 | Add OutboxRelayScheduler | “Create scheduled outbox relay that publishes events from DB.” |
| 10 | Integration test | “Add integration test verifying DLQ after 3 retries.” |

---

## 7. Useful Commands

```bash
# Bring up infra
docker compose up -d

# Verify Kafka
docker exec -it kafka kafka-topics --bootstrap-server localhost:9092 --list

# Apply Flyway migration
mvn -pl wallet-service flyway:migrate

# Run targeted build
mvn -pl wallet-service -am verify
