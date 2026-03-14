# Test Strategy

This document defines the **testing approach** for the Zero Project Horse Racing System.  
It ensures system correctness, resilience, and compliance through structured testing.

---

## 1. Principles
- **Shift Left** → validate rules early with unit and contract tests.
- **Specification-Driven** → tests derived from `bet-rules.yaml`, `event-schema.md`, and sequence diagrams.
- **Automation First** → all tests runnable in CI/CD.
- **Production-Like** → SIT/UAT/PreProd environments must use production-like data and infra.
- **Idempotency** → tests must be repeatable, safe to rerun.

---

## 2. Test Levels

### Unit Tests
- Validate domain logic in isolation (no external calls).
- Examples:
    - Bet validation against `bet-rules.yaml`.
    - Dividend calculation with dead heat rules.
    - Wallet debit/credit balance updates.

### Integration Tests
- Validate boundary interactions (REST/gRPC where explicitly approved) and asynchronous service-to-service flows.
- Examples:
    - Sale Terminal → Wagering (REST).
    - Wagering publishes bet events that Wallet / Pool consume asynchronously.
    - Settlement publishes payout/adjustment events that Wallet consumes asynchronously.

### Contract Tests
- Validate **Kafka events** match the governed JSON envelope and payload contracts under `docs/contracts/events/`.
- Ensure producers/consumers agree on payload format and required envelope metadata.
- Examples:
    - `zero.wagering.evt.v1` payloads conform to `com.zero.events.bet.v1.BetPlaced`.
    - `zero.settlement.evt.v1` payloads conform to `com.zero.events.settlement.v1.SettlementCompleted`.

### End-to-End (E2E) Tests
- Simulate full workflows.
- Examples:
    - Place Bet → Pool Updated → Settlement Completed → Wallet Credited.
    - Multi-leg bets (Double, Six Up).

### Non-Functional Tests
- **Performance** → high-volume bet placement under load.
- **Resilience** → chaos tests (Kafka broker down, Wallet Service slow).
- **Security** → penetration tests, LDAP/OIDC integration.
- **Compliance** → ensure audit logs generated for all critical events.

---

## 3. Test Environments

| Environment | Purpose | Data | Notes |
|-------------|---------|------|-------|
| **DEV** | Developer local validation | Synthetic | Mock external deps |
| **SIT** | Integration between services | Realistic subset | No mock data allowed |
| **UAT** | Business validation | Production-like | Mirrors prod configs |
| **PREPROD** | Final rehearsal | Near-production data | Blue/green testing |
| **PROD** | Production monitoring | Live | Synthetic probes only |

---

## 4. Data Management
- **Unit/Integration** → synthetic deterministic datasets.
- **SIT/UAT/PreProd** → sanitized production snapshots.
- **Prod** → synthetic probes only (no mock bets affecting pools).

---

## 5. Automation
- **CI/CD** runs unit + integration + contract tests.
- **Nightly builds** run E2E, performance, and chaos tests.
- **Pre-release gates** require UAT + PreProd pass.
- **Test reports** exported to centralized dashboard.

---

## 6. References
- [bet-rules.yaml](../rules/bet-rules.yaml) – source of truth for bet validation.
- [event-schema.md](../architecture/event-schema.md) – event contracts for Kafka.
- [placebet-seq.md](../sequences/placebet-seq.md) – reference for Place Bet E2E flows.
- [settle-seq.md](../sequences/settle-seq.md) – reference for Settlement E2E flows.
- [CLOUD-NATIVE.md](../CLOUD-NATIVE.md) – resilience and cloud-native testing.

---
