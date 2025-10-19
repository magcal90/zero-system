# Zero Project ADR Gap Analysis

## Overview

This document summarizes the **current ADR coverage** of the Zero Project (ADR-000 through ADR-010) and identifies **gaps** that require additional ADRs to achieve full architectural and operational maturity.

---

## ✅ Existing ADR Coverage

| ADR     | Title                                        | Status      | Notes                                                                                                    |
| ------- | -------------------------------------------- | ----------- | -------------------------------------------------------------------------------------------------------- |
| **000** | Microservices with Event-Driven Architecture | ✅ Accepted  | Establishes microservices and Kafka event-driven backbone, includes future UI and API Gateway expansion. |
| **001** | Events and Outbox Strategy                   | ✅ Accepted  | Defines transactional Outbox pattern for atomic event publishing.                                        |
| **002** | Idempotency for PlaceBet API                 | ✅ Accepted  | Prevents duplicate bet placement via Redis-based key deduplication.                                      |
| **003** | Settlement Formula Standardization           | 🟡 Proposed | Formalizes settlement formulas; needs versioning and rule engine integration.                            |
| **004** | Roll Bet Orchestration                       | ✅ Accepted  | Kafka-driven orchestration for multi-leg bets with stake carry-forward.                                  |
| **005** | Retail vs Online Wagering Split              | ✅ Accepted  | Defines split between cash-based (retail) and account-based (online) wagering.                           |
| **006** | Bitmask-Based Bet Selections                 | ✅ Accepted  | Standardizes 64-bit hex masks for fast settlement and compact storage.                                   |
| **007** | gRPC Service Contracts                       | ✅ Accepted  | REST for clients, gRPC for inter-service calls; versioned protobuf contracts.                            |
| **008** | Correlation & Tracking Identifiers           | ✅ Accepted  | Unifies `ticketId`, `betId`, and `correlationId` across Kafka and gRPC.                                  |
| **009** | Pool Service as Authoritative State          | ✅ Accepted  | Establishes Pool Service as canonical aggregator for pool totals/dividends.                              |
| **010** | Message Delivery Guarantees                  | ✅ Accepted  | Defines Kafka topic conventions, delivery semantics, and partition strategy.                             |

---

## ⚙️ Maturity Analysis by Layer

| Layer                          | ADR Coverage                            | Status      | Comments                                                          |
| ------------------------------ | --------------------------------------- | ----------- | ----------------------------------------------------------------- |
| **Architecture & Event Model** | ADR-000, 001, 010                       | ✅ Solid     | Event-driven foundation with delivery semantics defined.          |
| **Data & Persistence**         | ADR-004 (Database per Service), ADR-009 | ✅ Good      | Clear ownership; may add snapshot/versioning ADR for audits.      |
| **Domain Workflows**           | ADR-002, 004, 005, 006                  | ✅ Strong    | Covers idempotency, roll bets, channels, and selection encoding.  |
| **Integration Layer**          | ADR-007, *(future 011)*                 | ⚙️ Partial  | API Gateway and UI routing design pending in ADR-011.             |
| **Business Rules**             | ADR-003                                 | ⚙️ Proposed | Settlement formula design needs validation and version tagging.   |
| **Observability & Compliance** | —                                       | ❌ Missing   | No ADR on OpenTelemetry, audit trail retention, or log schema.    |
| **Security & Access Control**  | —                                       | ❌ Missing   | No ADR on OAuth2/OIDC, JWT scopes, or mTLS for internal services. |
| **DevOps & Deployment**        | —                                       | ❌ Missing   | CI/CD, Helm/Argo deployment, config management need definition.   |
| **Resilience & Recovery**      | —                                       | ❌ Missing   | No ADR on retries, DLQs, replay policies, or failure isolation.   |
| **Testing & Certification**    | —                                       | ❌ Missing   | No ADR on test pyramid, saga testing, or RNG compliance checks.   |

---

## 🧩 Recommended New ADRs

| ADR         | Title                                               | Intent                                                                     |
| ----------- | --------------------------------------------------- | -------------------------------------------------------------------------- |
| **ADR-011** | **API Gateway and Unified Front-End Access**        | Defines gateway routing, authentication, throttling, and UI integration.   |
| **ADR-012** | **Observability, Logging, and Distributed Tracing** | Standardizes log schema, OpenTelemetry usage, and correlation propagation. |
| **ADR-013** | **Security and Access Control Model**               | Details OAuth2/OpenID Connect, JWT scopes, service-to-service trust.       |
| **ADR-014** | **Resilience and Error Handling Strategy**          | Defines retry, DLQ, and circuit breaker handling for Kafka and gRPC.       |
| **ADR-015** | **Configuration and Deployment Strategy**           | Outlines Kubernetes deployment, CI/CD pipeline, and config versioning.     |
| **ADR-016** | **Testing and Certification Framework**             | Specifies unit, integration, saga, and RNG certification testing.          |
| **ADR-017** | **Compliance and Audit Policy**                     | Defines retention, replay, and regulator audit mechanisms.                 |

---

## 🧠 Refinement Recommendations for Existing ADRs

| ADR         | Suggested Improvement                                                                   |
| ----------- | --------------------------------------------------------------------------------------- |
| **ADR-001** | Add Outbox retention & cleanup policy; note retry backoff thresholds.                   |
| **ADR-003** | Define `formulaVersionId` and reference rule engine implementation (e.g., Drools/YAML). |
| **ADR-004** | Clarify retry logic for failed roll leg publication and DLQ handling.                   |
| **ADR-006** | Add database migration strategy for mask columns.                                       |
| **ADR-008** | Extend correlation schema to include trace/span IDs for observability.                  |
| **ADR-009** | Define pool locking and SLA consistency window (e.g., within race jump).                |
| **ADR-010** | Add explicit DLQ retention and replay policy.                                           |

---

## 🚀 Next Steps

1. Create **ADR-011: API Gateway and Unified Front-End Access** to formalize gateway and UI integration.
2. Follow with **ADR-012 (Observability)** and **ADR-013 (Security)** to close operational and compliance gaps.
3. Introduce **ADR-015 (Deployment)** and **ADR-016 (Testing)** before first production release.
4. Maintain ADR cross-links via `docs/ADR-INDEX.md` for audit traceability.
5. Promote ADR-003 to **Accepted** once validated by test settlement cases.

---

**Conclusion:**
The Zero Project ADRs form a robust architectural foundation that is 80–85% complete. The remaining ADRs (011–017) will elevate the system from a well-designed architecture to a production-grade, auditable, and regulator-compliant betting platform.
