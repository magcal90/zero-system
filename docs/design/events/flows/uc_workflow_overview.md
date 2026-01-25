# UC-Workflow Overview

This document summarizes the **end-to-end wagering workflow** across all four primary use cases — from bet placement to final settlement — providing a holistic view of how Zero Project's event-driven architecture coordinates between services.

Refer to [`UC-WorkflowOverview.puml`](docs/design/diagrams/events/UC-WorkflowOverview.puml) for the complete sequence diagram.

---

## Overview
The race wagering lifecycle in Zero Project spans four main use cases:

| Use Case | Description | Primary Services |
|-----------|--------------|------------------|
| **UC-001 Place Bet** | Bettor submits bet slip; system validates, debits funds, and registers bets. | Wagering, Wallet, Pool, Event |
| **UC-002 Close Race** | Operator or scheduler closes the race for betting at jump time. | Event, Wagering, Pool, Event Info |
| **UC-003 Publish Race Result** | Race results are imported or entered, triggering dividend computation. | Event, Settlement, Pool, Event Info |
| **UC-004 Settle Bets** | Settlement Service processes dividends, credits winners, and finalizes the race. | Settlement, Wallet, Pool, Event, Event Info |

Each stage emits domain events over Kafka to maintain **loose coupling**, **eventual consistency**, and **resilient replay** for recovery.

---

## Lifecycle Summary

### **Stage 1 – UC-001 Place Bet**
- Bettor submits `BetSlip`.
- Wagering Service validates entries, debits Wallet (for online), and registers bets with Pool Service.
- On success, `bet.accepted` events are published; on failure, `bet.rejected` or `wallet.refund.requested` issued.

**Outcome:** Bets recorded and funds secured before race closure.

---

### **Stage 2 – UC-002 Close Race**
- At scheduled jump or operator command, Event Service updates race and pool states to `CLOSED` / `LOCKED`.
- Publishes `event.race.closed` → consumed by Wagering, Pool, and Event Info services.
- In-flight bets rejected and refunded via Saga compensation.

**Outcome:** Betting ceases, pool totals frozen for upcoming results.

---

### **Stage 3 – UC-003 Publish Race Result**
- Operator imports or confirms official results.
- Event Service publishes `event.race.result.published`.
- Settlement Service computes dividends and publishes `dividend.declared` per pool.
- Pool and Event Info Services update to `RESULTED` state and display dividends.

**Outcome:** Results and dividends officially declared.

---

### **Stage 4 – UC-004 Settle Bets**
- Settlement Service retrieves all accepted bets for the race and applies dividends.
- For each winner: `wallet.credit.requested` → processed by Wallet Service.
- On completion: `pool.settled`, `race.settled`, and `settlement.completed` events published.
- Event Info updates payout displays and reporting dashboards.

**Outcome:** All bets settled; wallets credited; race marked as `SETTLED`.

---

## Cross-Service Event Flow Summary

| Event | Producer | Key Consumers | Purpose |
|--------|-----------|----------------|----------|
| `bet.accepted` | Wagering | Pool, Event Info | Register accepted bets. |
| `wallet.debit.requested` | Wagering | Wallet | Deduct stake funds. |
| `wallet.refund.requested` | Wagering | Wallet | Refund failed or late bets. |
| `event.race.closed` | Event | Wagering, Pool, Event Info | Lock race and stop betting. |
| `event.race.result.published` | Event | Settlement, Pool, Event Info | Announce official results. |
| `dividend.declared` | Settlement | Pool, Event Info | Declare pool dividends. |
| `wallet.credit.requested` | Settlement | Wallet | Credit winners’ accounts. |
| `pool.settled` | Settlement | Event | Notify pool settlement completion. |
| `race.settled` | Settlement | Event, Event Info | Mark race fully settled. |
| `settlement.completed` | Settlement | Event Info | Summarize total payouts and refunds. |

---

## End-to-End Lifecycle
- **PlaceBet → CloseRace → PublishResult → SettleBets** completes one full race lifecycle.
- Each phase emits atomic domain events supporting CQRS projections and distributed Saga orchestration.
- All services maintain idempotent event handlers and recoverable offsets for resilience.

---

## References
- [`UC-001-PlaceBet.md`](docs/design/domain/usecases/UC-001-PlaceBet.md)
- [`UC-002-CloseRace.md`](docs/design/domain/usecases/UC-002-CloseRace.md)
- [`UC-003-PublishRaceResult.md`](docs/design/domain/usecases/UC-003-PublishResult.md)
- [`UC-005-SettlePayouts.md`](docs/design/domain/usecases/UC-005-SettlePayouts.md)
- [`UC-WorkflowOverview.puml`](docs/design/diagrams/events/workflow-orchestrator.puml)
- [`EVENT-SCHEMA.md`](docs/architecture/event-schema.md)
