# Zero Project – System Event Map Summary

## 1. Overview
This document explains the `system-event-map.puml` diagram, which visualizes event choreography across all Zero Project services using Kafka topics.

The diagram illustrates how domain events propagate from origin (source service) to consumers, forming the backbone of Zero Project’s **event-driven, CQRS-oriented microservices architecture**.

---

## 2. Event Domains
| Domain | Service | Topic Prefix | Purpose |
|---------|----------|---------------|----------|
| 🏇 Race Events | Event Service | `race.*` | Lifecycle of meetings, races, and pools (open, close, results). |
| 💰 Wagering | Wagering Service | `bet.placed`, `wallet.debit.*` | Bet intake and saga coordination. |
| 🧾 Bet Pool | Bet Pool Service | `bet.registered`, `pool.totals` | Accepted bets and tote pool aggregation. |
| ⚖️ Settlement | Settlement Service | `bet.settled`, `reconcile.report` | Final payout computation. |
| 💳 Wallet | Wallet Service | `wallet.debit.*`, `wallet.credit.*`, `transaction.created` | Monetary ledger and fund movement. |
| 📊 Event Info | Event Info Service | (consumes) | Read-only aggregation for public APIs. |
| 🔄 Workflow | Workflow Orchestrator | `leg.settled.v1`, `rollbet.continued`, `workflow.completed` | Automates multi-leg and roll bet processes. |

---

## 3. Topic Naming Convention
All topics follow a **`<domain>.<action>`** pattern, lowercase with dots for hierarchy.

### Examples:
- `race.opened` – a new race is open for betting.
- `bet.registered` – bet accepted into a pool.
- `wallet.credit.completed` – funds credited to bettor’s wallet.
- `rollbet.continued` – next leg of a roll bet initiated.

**Prefixes** help identify the owning service and route to corresponding consumer groups.

---

## 4. Event Partitioning Strategy
| Domain | Partition Key | Reason |
|---------|----------------|--------|
| `race.*` | `raceId` | Preserve ordering per race. |
| `bet.*` | `betId` | Ensure sequential updates for the same bet. |
| `wallet.*` | `walletId` | Guarantee consistent credit/debit ordering. |
| `pool.*` | `poolId` | Aggregate totals per pool. |
| `workflow.*` | `workflowId` | Manage workflow step order. |

Kafka partitions are configured to ensure per-entity ordering and parallelism across races or pools.

---

## 5. Retention Policy
| Topic Type | Retention | Rationale |
|-------------|------------|------------|
| Operational (`bet.*`, `wallet.*`) | 7–14 days | Short-term replay for recovery. |
| Audit (`bet.settled`, `wallet.credit.completed`) | 90+ days | Compliance trace and dispute resolution. |
| Reference (`race.*`, `pool.*`) | 30 days | Allows rehydration of read models. |
| Archival (compacted topics) | Indefinite | Event sourcing backup. |

---

## 6. Error Handling and DLQs
Each service owns its own **Dead Letter Queue (DLQ)** topic for failed message processing.
- e.g., `bet.settled.dlq`, `wallet.credit.dlq`

DLQ processing rules:
1. Retry once automatically (Spring Retry or consumer config).
2. Manual triage for persistent errors.
3. Replay via admin script after correction.

---

## 7. Observability
- **Metrics:** per-topic lag, processing latency, success/failure ratio.
- **Tracing:** event headers carry `correlationId`, `causationId` for distributed tracing.
- **Dashboards:** show race-level throughput and wallet credit time.

---

## 8. Event Choreography Overview
Sequence of primary events:

```plaintext
1️⃣ Event Service → race.opened
2️⃣ Wagering → bet.placed
3️⃣ Bet Pool → bet.registered
4️⃣ Settlement → bet.settled
5️⃣ Wallet → wallet.credit.completed
6️⃣ Event Info → updates display
7️⃣ Orchestrator → rollbet.continued (if applicable)
```

This sequence guarantees eventual consistency between betting, payout, and reporting.

---

## 9. Future Extensions
- Introduce **schema registry** for all event contracts.
- Support **CDC (Change Data Capture)** as alternative to outbox.
- Add **tiered storage** for long-term retention of key topics.

---

## 10. References
- `system-event-map.puml` – cross-service event topology.
- `settlement/event-flow.md` – payout flow details.
- `wagering/placebet-saga.puml` – Saga orchestration.
- ADR-007: Event-driven Architecture Decision Record.

---
**End of File – system-event-map.md**
