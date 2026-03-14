# CONSIDERATIONS.md
> **Zero Project – Architectural Considerations and Alternatives**  
> This document records open discussions, trade-offs, and deferred decisions that shaped (or may later reshape) the architecture.

---

## 1) Purpose

While **SYSTEM-DESIGN.md** and **SERVICE-DEPENDENCIES.md** define the “current truth,” this document preserves **rationale and trade-offs** that guided key design decisions — especially when multiple viable approaches existed.

It helps future engineers:
- Understand *why* certain paths were chosen.
- Reconsider alternatives as business or technology evolves.
- Maintain architectural consistency when expanding scope (sports, lottery, retail, etc.).

---

## 2) Betting Lifecycle Considerations

| Topic | Option(s) Discussed | Decision / Current Approach | Rationale |
|--------|--------------------|-----------------------------|------------|
| **Bet Prioritization near Race Jump** | Prioritize bets by race jump time vs FIFO order | ✅ Keep FIFO, early cutoff before jump | Fairness and regulatory compliance outweigh marginal throughput. |
| **Grace Period after Race Close** | Allow few seconds delay for acceptance | ❌ Rejected | Violates integrity; may lead to disputes. |
| **Wallet Debit Timing** | Debit immediately vs pre-authorization hold | ✅ Immediate debit | Simplifies Saga compensation; reduces orphan holds. |
| **Refund Surge Mitigation** | Early cutoff, refund queue batching, pre-hold model | ✅ Early cutoff + refund batching | Keeps wallet consistent while managing burst load. |
| **Favourite Determination** | Stake snapshot vs real-time at race close | ✅ Snapshot | Ensures reproducibility in audit replays. |
| **Roll Bet Stake Carry Forward** | Option A: Refund-intermediate | Option B: Carry-forward internally | ✅ Adopt Option B (internal carry-forward) | Wallet debited once; avoids interim payout/refund noise. |

---

## 3) Settlement & Dividend Computation

| Topic | Option(s) Discussed | Decision / Current Approach | Notes |
|--------|--------------------|-----------------------------|-------|
| **Separate Resulting Service** | Compute dividends apart from settlement | ✅ Combined for MVP | Will separate in future for scalability. |
| **Rounding Rule** | Round down vs nearest | ✅ Truncate (floor) | Prevents overpayment; regulatory standard. |
| **Concurrency Model** | Direct ConcurrentHashMap vs Queue Worker | ✅ Hybrid (default to LongAdder, optional queue) | Balances performance and determinism. |
| **Dividend Correction Handling** | Full recompute vs delta adjustment | ✅ Delta Adjustment | Efficient, preserves audit trail. |
| **Dead Heat Partitioning** | Lookup tables per bet type vs algorithmic | ✅ Algorithmic tables per type | Supports future automation of rule variations. |

---

## 4) Architecture & Infrastructure

| Topic | Option(s) | Decision / Current | Reason |
|--------|------------|------------------|--------|
| **Monolith vs Microservices** | Modular monolith, service mesh, or split microservices | ✅ Microservices | Aligns with Clean/DDD boundaries, scalability. |
| **Message Broker** | Kafka vs RabbitMQ vs Pulsar | ✅ Kafka | Mature ecosystem, strong exactly-once semantics, partition scalability. |
| **Saga Implementation** | Choreography vs Orchestration | ✅ Orchestration (Workflow Service) | Better control for Roll Bets & compensations. |
| **Outbox Implementation** | Debezium CDC vs Application outbox table | ✅ Debezium CDC outbox | Standardized repository-wide event publication path. |
| **API Style** | REST-first vs gRPC-first | ✅ REST at the edge, gRPC only for synchronous decision boundaries | Avoids turning cross-service state propagation into RPC coupling. |
| **Data Store Choice** | Postgres vs MySQL vs Oracle | ✅ PostgreSQL | Balance of performance, JSONB support, and open licensing. |
| **Schema Management** | Liquibase vs Flyway | ✅ Flyway | Lightweight and script-friendly for CI/CD. |
| **Kubernetes vs Docker Compose** | Local Compose, production K8s | ✅ K8s | Cloud-ready with service discovery, autoscaling. |

---

## 5) Event-Driven Design

| Concern | Alternatives | Chosen Approach | Rationale |
|----------|---------------|----------------|------------|
| **Event Delivery Guarantee** | At-least-once vs Exactly-once | ✅ Exactly-once via Outbox + Kafka Idempotency | Prevent duplicate wallet credits. |
| **Event Schema** | Avro vs Protobuf vs JSON contracts | ✅ JSON for CDC Kafka payloads; protobuf reserved for synchronous RPC contracts | Matches ADR-018 and the active outbox transport. |
| **Event Replay** | Full log replay vs checkpoint rebuild | ✅ Checkpoint rebuild + snapshot | Faster recovery, audit replays still possible. |
| **Error Recovery** | Dead-letter topic vs reprocess flag | ✅ DLQ per domain | Simplifies monitoring and manual intervention. |

---

## 6) Database Design

| Topic | Option(s) | Decision | Remarks |
|--------|-----------|----------|----------|
| **Shared vs Dedicated Databases** | Shared schema per service vs 1 DB per service | ✅ Dedicated per service | Supports independent scaling and DR. |
| **Cross-Service Read Access** | Foreign key joins vs Event projections | ✅ Projections | Ensures autonomy and versioned schema evolution. |
| **Partitioning Strategy** | Pool-based vs Time-based | ✅ Pool-based (by raceId + betType) | Aligns with natural workload partition. |
| **Audit Retention** | Archive vs Active partition | ✅ Archive after N months | Optimizes hot data performance. |

---

## 7) Resilience & Scaling

| Scenario | Consideration | Adopted Strategy |
|-----------|----------------|-----------------|
| **Peak Race Hours / World Cup Load** | Horizontal scale vs auto queue buffering | ✅ Horizontal scale with backpressure controls |
| **Commingling Link Failures** | Fallback to local tote vs abandon | ✅ Decouple to local pool on timeout |
| **Data Center Failover** | Active-active vs active-standby | ✅ Active-active across 3 sites |
| **Cache Consistency** | Central Redis vs local cache + events | ✅ Local cache + Kafka sync events |
| **Network Partitions** | Async retry with Outbox | ✅ Retry + idempotency keys |

---

## 8) Observability & Security

| Aspect | Options | Adopted |
|--------|----------|----------|
| **Logging** | Central ELK vs OpenTelemetry | ✅ OpenTelemetry (standardized) |
| **Metrics** | Prometheus vs Datadog | ✅ Prometheus |
| **Tracing** | Jaeger vs Zipkin | ✅ Jaeger |
| **AuthN/AuthZ** | JWT vs OAuth2 | ✅ JWT (internal), OAuth2 for external APIs |
| **Audit Trail** | Application logs vs immutable ledger | ✅ Ledger (Settlement & Wallet) |

---

## 9) Future Enhancements (Deferred Ideas)

| Idea | Description | Why Deferred |
|------|--------------|---------------|
| **Smart Bet Router** | Prioritize bets dynamically by race start time | Adds complexity; revisit after MVP. |
| **Dynamic Pool Weighting** | Adjust commissions based on volume tiers | Requires rule/regulator approval. |
| **Commingling Gateway** | Full protocol abstraction for multiple tote links | Out of MVP scope. |
| **Machine Learning for Odds Estimation** | Predict favorite selection dynamically | Phase 2 feature; separate domain. |
| **Distributed Workflow Engine** | Replace custom orchestrator with Temporal.io | Evaluate after stability phase. |
| **Kafka Schema Registry** | Optional for Protobuf evolution | Introduce later for schema governance. |
| **Redis Snapshot Cache for Event Info** | Precomputed odds/results | Defer until load justifies it. |

---

## 10) Summary

✅ Adopt **Clean Architecture + DDD** as foundation.  
✅ Prioritize **determinism, auditability, and fault isolation**.  
✅ Favor **asynchronous event propagation** for cross-service business state; use **synchronous RPC only for true decision boundaries**.  
✅ Maintain **single responsibility and bounded context** per service.  
✅ Keep **this file alive** — update after every major ADR or post-mortem.

---
