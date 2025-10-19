# Zero Project Architecture Decision Record Index

This index provides an overview of all Architecture Decision Records (ADRs) for the **Zero Project Betting Platform**. Each ADR captures a significant design or implementation decision aligned with Clean Architecture, Domain-Driven Design (DDD), and event-driven microservices principles.

---

| ADR           | Title                                           | Status      | Summary                                                                                                               |
|---------------| ----------------------------------------------- | ----------- | --------------------------------------------------------------------------------------------------------------------- |
| **000**       | Microservices with Event-Driven Architecture    | ✅ Accepted  | Core architectural blueprint defining service boundaries, Kafka event backbone, and future API Gateway/UI expansion.  |
| **001**       | Events and Outbox Strategy                      | ✅ Accepted  | Transactional Outbox pattern ensuring atomic DB + event publishing for reliable, replayable events.                   |
| **002**       | Idempotency for PlaceBet API                    | ✅ Accepted  | Prevents duplicate bet placements via `idempotency_key` scoped to customer/cart.                                      |
| **003**       | Settlement Formula Standardization              | 🟡 Proposed | Defines canonical settlement formulas, rounding rules, and versioned rule snapshots for regulatory reproducibility.   |
| **004**       | Roll Bet Orchestration                          | ✅ Accepted  | Kafka-driven orchestration of multi-leg bets with internal stake carry-forward and Saga compensation.                 |
| **004b (DB)** | Database per Service Pattern                    | ✅ Accepted  | Enforces schema isolation and eventual consistency per bounded context; CQRS projections for read models.             |
| **005**       | Retail vs Online Wagering Split                 | ✅ Accepted  | Separates low-latency retail (cash) and account-based online wagering with shared Bet Calculator logic.               |
| **006**       | Bitmask-Based Bet Selections                    | ✅ Accepted  | Encodes all bet types (WIN, PLACE, BOX, BANKER) as 64-bit hex masks for fast settlement and compact storage.          |
| **007**       | gRPC Service Contracts                          | ✅ Accepted  | REST for external clients, gRPC for internal calls; versioned protobuf schemas as the canonical contracts.            |
| **008**       | Correlation & Tracking Identifiers              | ✅ Accepted  | Standardizes `correlationId`, `ticketId`, and `betId` across Kafka, gRPC, and persistence for traceability.           |
| **009**       | Pool Service as Authoritative State             | ✅ Accepted  | Retains Pool Service as the canonical source for pool totals, dividends, and validations; Kafka for projections.      |
| **010**       | Message Delivery Guarantees                     | ✅ Accepted  | Defines Kafka delivery semantics (at-least/exactly-once), topic naming, idempotency, and partitioning keys.           |
| **011**       | API Gateway and Unified Front-End Access        | ✅ Accepted  | Introduces centralized Gateway for routing, OAuth2/OIDC auth, throttling, GraphQL/SSE passthrough, and observability. |
| **012**       | Observability, Logging, and Distributed Tracing | ✅ Accepted  | Implements OpenTelemetry, structured JSON logs, and golden-signal metrics for traceable, auditable operations.        |
| **013**       | Security and Access Control Model               | ✅ Accepted  | Defines OIDC-based auth, scopes/roles, mTLS, Kafka ACLs, encryption, secrets rotation, and supply-chain security.     |
| **014**       | Resilience and Error Handling Strategy          | ✅ Accepted  | Establishes retry, timeout, circuit breaker, DLQ, replay, and compensation patterns for fault tolerance.              |
| **015**       | Configuration and Deployment Strategy           | ✅ Accepted  | GitOps-driven CI/CD using Helm/Kustomize, Argo CD, Vault, SBOM signing, and canary/blue-green rollouts.               |
| **016**       | Testing and Certification Framework             | ✅ Accepted  | Defines test pyramid, contract/e2e/saga testing, settlement certification, RNG determinism, and CI gates.             |
| **017**       | Compliance and Audit Policy                     | ✅ Accepted  | Immutable audit logs, retention/replay, PII governance, access logging, and regulator reporting standards.            |

---

## ADR Relationships Overview

**Foundational Layer:**

* ADR‑000, ADR‑001, ADR‑004b, ADR‑007, ADR‑010
  → Core event-driven microservices and infrastructure patterns.

**Domain & Workflow Layer:**

* ADR‑002, ADR‑004, ADR‑005, ADR‑006, ADR‑009
  → Domain orchestration, idempotency, bitmask modeling, pool authority.

**Interface & Access Layer:**

* ADR‑011, ADR‑013
  → Gateway routing, auth, and access control.

**Operational Layer:**

* ADR‑012, ADR‑014, ADR‑015
  → Observability, resilience, and deployment governance.

**Assurance & Compliance Layer:**

* ADR‑016, ADR‑017
  → Testing, certification, compliance, and audit traceability.

---

## Notes

* All ADRs reside under `docs/adr/` and are versioned with the repository.
* Proposed ADRs (e.g., ADR‑003) are staged until validated in CI or test certification harness.
* Cross-references appear in the **Related ADRs** section of each file.
* This index should be updated whenever new ADRs are added or statuses change.

---

**Last Updated:** 2025‑10‑20
