Non-canonical legacy reference: this design context map is descriptive and may include historical event/topic examples. Active API/event contracts are defined by `docs/specs/openapi/` and `docs/contracts/events/event-catalog.yaml` under `docs/contracts/events/EVENT-GOVERNANCE.md`.

# Context Map

This document describes the **Bounded Contexts** and their relationships in the Zero Project Horse Racing System.  
It follows Domain-Driven Design (DDD) principles to identify boundaries, responsibilities, and integration patterns.

---

## 1. Bounded Contexts

### Betting Context
- **Services**: Wagering, Bet Pool, Settlement
- **Responsibility**: Manage bet placement, pool aggregation, odds, and settlement.
- **Core Entities**: Bet, Pool, Dividend, Settlement
- **Interfaces**: REST (Sale Terminal → Wagering), gRPC (Wagering → Pool/Wallet), Kafka events (for example `zero.wagering.evt.v1`, `zero.pool.evt.v1`, `zero.settlement.evt.v1`).

### Account Context
- **Services**: Account Sale, Wallet
- **Responsibility**: Manage customer accounts and wallet balances.
- **Core Entities**: Account, Wallet, Transaction
- **Interfaces**: REST (external top-ups), gRPC (Wallet <-> Wagering/Settlement), Kafka (`wallet.debited`, `wallet.credited`).

### Event Context
- **Services**: Event, Event Info
- **Responsibility**: Race lifecycle management, publishing race info and results.
- **Core Entities**: Race, Result, RaceStatus
- **Interfaces**: gRPC (Event <-> Pool/Settlement), Kafka (`race.created`, `race.closed`, `results.declared`).

### Integration Context
- **Services**: Workflow Orchestrator, File Processing, Notification, Web Publisher, Data Sync, Logging & Monitoring
- **Responsibility**: Cross-cutting orchestration, external integrations, compliance, observability.
- **Core Entities**: Workflow, Notification, Report, SyncJob
- **Interfaces**: Kafka (consume system events, publish `workflow.completed`), File/FTP, Email/SMS, APIs.

---

## 2. Relationships

- **Betting ↔ Account**
    - **Pattern**: Customer–Supplier
    - **Description**: Betting requires Wallet debits/credits to validate bets and process payouts.
    - **Integration**: Synchronous gRPC + Kafka for audit.

- **Betting ↔ Event**
    - **Pattern**: Upstream–Downstream
    - **Description**: Event provides races and results; Betting consumes this data to close pools and calculate dividends.
    - **Integration**: gRPC + Kafka (`race.closed`, `results.declared`).

- **Betting ↔ Integration**
    - **Pattern**: Published Language
    - **Description**: Integration consumes published events and performs workflows (notifications, reports, publishing).
    - **Integration**: Kafka-driven, asynchronous.

- **Account ↔ Integration**
    - **Pattern**: Shared Kernel
    - **Description**: Both contexts share `Transaction` and `Wallet` concepts for compliance reporting.
    - **Integration**: Kafka events consumed by Reporting/Data Sync.

---

## 3. Context Map Diagram (PlantUML)

```plantuml
@startuml ContextMap
!include <C4/C4_Context>

System_Boundary(betting, "Betting Context") {
  Container(wagering, "Wagering Service", "Handles bet placement")
  Container(pool, "Bet Pool Service", "Aggregates bets, calculates odds")
  Container(settlement, "Settlement Service", "Dividends & payouts")
}

System_Boundary(account, "Account Context") {
  Container(wallet, "Wallet Service", "Funds, transactions")
  Container(accountSale, "Account Sale Service", "Account mgmt")
}

System_Boundary(event, "Event Context") {
  Container(eventService, "Event Service", "Race lifecycle")
  Container(eventInfo, "Event Info Service", "Race info & odds")
}

System_Boundary(integration, "Integration Context") {
  Container(orchestrator, "Workflow Orchestrator", "Multi-step workflows")
  Container(fileProc, "File Processing", "FTP/SFTP")
  Container(notification, "Notification Service", "Email/SMS/webhook")
  Container(webPub, "Web Publisher", "Real-time web updates")
  Container(sync, "Data Sync", "Departmental sync")
  Container(log, "Logging & Monitoring", "Audit, observability")
}

Rel(wagering, wallet, "Debits/Credits (gRPC)")
Rel(pool, eventService, "Race status, results (gRPC)")
Rel(settlement, wallet, "Payouts (gRPC)")
Rel(settlement, orchestrator, "SettlementCompleted (Kafka)")
Rel(wagering, pool, "BetPlaced (Kafka)")
Rel(eventService, eventInfo, "RaceCreated/Closed (Kafka)")
Rel(orchestrator, notification, "Trigger notifications")
Rel(orchestrator, webPub, "Publish to frontend")
Rel(orchestrator, sync, "Data sync jobs")
Rel(*, log, "All events consumed for audit")

@enduml
