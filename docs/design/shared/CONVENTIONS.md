Non-canonical legacy reference: this document is descriptive and may contain historical examples. Normative contract rules are in `docs/GOVERNANCE.md`, `docs/contracts/events/EVENT-GOVERNANCE.md`, `docs/contracts/events/event-catalog.yaml`, and `docs/specs/openapi/`.

# Conventions
...

This document defines the conventions for the Zero Project Horse Racing System.  
It ensures consistency across microservices, events, schemas, and documentation.

---

## 1. General Principles
- Follow **Clean Architecture / Hexagonal** layering.
- Use **Domain-Driven Design (DDD)** terms from `DOMAIN-GLOSSARY.md`.
- Favor **explicitness over cleverness**.
- Treat code and specifications as **first-class documentation**.

---

## 2. Naming Conventions

### Services
- Service names are **singular, domain-oriented**, suffixed with `Service`.
    - e.g., `WageringService`, `WalletService`, `SettlementService`.

### Packages / Modules
- Java: `com.zero.<context>.<service>`
- YAML/JSON: lowercase with dashes, e.g., `bet-rules.yaml`.

### Kafka Topics
- Format: `zero.<service>.<type>.v<schemaVersion>` (all lowercase, dot-separated).
    - e.g., `zero.wagering.evt.v1`, `zero.pool.evt.v1`, `zero.settlement.cmd.v1`.

### Database Tables
- Singular, uppercase, underscore-separated.
    - e.g., `BET`, `POOL`, `SETTLEMENT`.
- Columns: uppercase, underscore-separated.
    - e.g., `BET_ID`, `CUSTOMER_ID`.

---

## 3. Code Style

### Java (Spring Boot)
- Use **Java 17+**.
- Lint with **Checkstyle/PMD/SpotBugs**.
- One aggregate root per bounded context.
- Use **record** for immutable DTOs.
- Exception messages must be clear and mapped to error codes.

### gRPC
- Service names PascalCase, method names camelCase.
    - e.g., `WalletService.DebitFunds()`.
- Messages PascalCase fields camelCase.
    - e.g., `message BetPlaced { string betId; }`.
- Use gRPC only for synchronous decision boundaries.
- Do not introduce gRPC for cross-service business state propagation when an event-fed projection or local cache is sufficient.

### REST
- Base path = `/api/v1/<resource>`.
- Resources pluralized, IDs as path params.
    - e.g., `POST /api/v1/bets/{betId}/cancel`.

---

## 4. Events

- All events follow the **envelope + payload** format (`event-schema.md`).
- `eventType` = Kafka topic.
- Event keys = `eventId` (UUID).
- `correlationId` required for workflows (e.g., bet → settlement).
- CDC outbox events are JSON payloads on Kafka.
- Events are the default mechanism for cross-service business state propagation.

---

## 5. Documentation

- All specs in `/docs` are **Markdown** (`.md`).
- Machine-readable rules in `/docs/rules/*.yaml`.
- Diagrams in `/diagrams/*.puml`, rendered into PNG/SVG.
- ADRs in `/docs/adr/*.md`, numbered sequentially.
- Test strategy documented in `TEST-STRATEGY.md`.

---

## 6. Git & Repo

- Branch naming: `<context>/<feature>` → e.g., `betting/place-bet-api`.
- Commits: imperative, present tense.
    - e.g., `Add Wallet debit validation`.
- PRs: must reference **use case** and **ADR** if applicable.

---

## 7. Testing

- Unit tests required for all domain logic.
- Integration tests for REST/gRPC endpoints.
- Contract tests for Kafka events.
- Test data never mocked in SIT/UAT (see `TEST-STRATEGY.md`).

---

## 8. Security & Compliance

- All secrets stored in Kubernetes Secrets / Vault.
- No credentials in code or config.
- Audit logs immutable.
- Code reviews mandatory for security-sensitive modules.

---

## 9. References
- [DOMAIN-GLOSSARY.md](DOMAIN-GLOSSARY.md)
- [bet-rules.yaml](../rules/bet-rules.yaml)
- [event-schema.md](../architecture/event-schema.md)
- [TEST-STRATEGY.md](TEST-STRATEGY.md)

---
