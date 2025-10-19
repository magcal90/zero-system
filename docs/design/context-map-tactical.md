# Zero Project – Tactical Context Map

This document presents the **tactical design view** of the Zero Project, showing how **aggregates, entities, and value objects** are organized within each **bounded context**.  
It complements the Strategic Context Map by detailing the internal model structure of each domain.

See also:  
- [`context-map-strategic.md`](./context-map-strategic.md)  
- [`domain-diagram.puml`](./domain-diagram.puml)

---

## 🧱 Overview

The Zero Project adopts **Domain-Driven Design (DDD)** with a **Clean / Hexagonal Architecture** approach:
- **Domain Layer** → Entities, Aggregates, Value Objects, Domain Events  
- **Application Layer** → Use Cases, Command Handlers, Orchestrations  
- **Infrastructure Layer** → Persistence, Messaging, Adapters (Kafka, REST, gRPC)  

Each bounded context encapsulates its own **ubiquitous language** and **aggregate roots**, ensuring clear separation and high cohesion.

---

## ⚙️ Bounded Contexts and Tactical Model

### **1. Event Bounded Context**
**Purpose:** Acts as the *system of record* for race and pool lifecycle.

**Aggregates:**
- **Race** *(Aggregate Root)*  
  - Entities: `Horse`, `Jockey`, `Trainer`  
  - Value Objects: `RaceId`, `StartTime`, `Status`, `Venue`, `LocalTimeZone`
  - Domain Events: `RaceOpened`, `RaceClosed`, `RaceResultPublished`

- **Meeting**  
  - Entities: `Race` (collection)
  - Value Objects: `MeetingId`, `MeetingDate`, `Location`

**Responsibilities:**
- Maintains race schedules and statuses.
- Publishes race lifecycle events to Kafka.

---

### **2. Wagering Bounded Context**
**Purpose:** Handles bet placement, validation, and orchestration.

**Aggregates:**
- **BetBatch** *(internal aggregate for submission)*  
  - Entities: `Bet`, `RejectedBet`
  - Value Objects: `BatchId`, `SubmitTime`, `ChannelId`

- **Bet** *(Aggregate Root)*  
  - Entities: `BetSelection`
  - Value Objects: `BetId`, `PoolId`, `Stake`, `NumCombinations`, `TotalAmount`
  - Domain Events: `BetPlaced`, `BetRejected`, `TicketIssued`

- **Ticket** *(customer-facing aggregate)*  
  - Value Objects: `TicketId`, `IssuedAt`, `ChannelRef`, `AccountRef`
  - Relationships: contains accepted `Bet` entities only.

**Value Objects:**
- `SelectionMask` (for fast settlement checks)
- `CombinationSet` (for box/system expansions)
- `Stake` (immutable money object)

**Responsibilities:**
- Validates bet against Event and Pool.
- Calculates combinations, stake, and total value.
- Coordinates Saga with Wallet and Pool services.
- Issues digital or physical tickets.

---

### **3. Pool Bounded Context**
**Purpose:** Aggregates all bets into pools and computes odds.

**Aggregates:**
- **BetPool** *(Aggregate Root)*  
  - Entities: `PoolLeg`, `PoolTotal`, `PoolDividend`
  - Value Objects: `PoolId`, `RaceId`, `PoolType`, `Status`
  - Domain Events: `PoolUpdated`, `PoolClosed`, `DividendCalculated`

**Value Objects:**
- `PoolStakeTotal`
- `CommissionRate`
- `CarryForwardAmount`

**Responsibilities:**
- Manages pool lifecycle (Open → Closed → Resulted).
- Computes interim and final odds.
- Feeds Settlement with pool totals.

---

### **4. Settlement Bounded Context**
**Purpose:** Applies results and computes payouts.

**Aggregates:**
- **SettlementBatch** *(Aggregate Root)*  
  - Entities: `SettledBet`, `SettlementResult`
  - Value Objects: `BatchId`, `RaceId`, `PoolId`, `Dividend`, `ResultMask`
  - Domain Events: `DividendDeclared`, `BetSettled`, `MultiLegBetCompleted`

**Value Objects:**
- `Dividend` (truncated to nearest dollar)
- `WinningMask`, `PlaceMask`
- `RefundAmount`

**Responsibilities:**
- Consumes results from Event and pool totals from Pool.
- Computes dividends using Resulting rules.
- Settles bets and emits wallet credit requests.

---

### **5. Account & Wallet Bounded Context**
**Purpose:** Manages bettor accounts and immutable transaction ledger.

**Aggregates:**
- **Account** *(Aggregate Root)*  
  - Entities: `LinkedWallet`
  - Value Objects: `AccountId`, `Username`, `Status`

- **Wallet** *(Aggregate Root)*  
  - Entities: `Transaction`
  - Value Objects: `WalletId`, `Balance`, `Currency`
  - Domain Events: `WalletDebited`, `WalletCredited`, `WalletDebitFailed`

- **Transaction** *(immutable entity)*  
  - Value Objects: `TransactionId`, `Type`, `Amount`, `ReferenceId`, `CreatedAt`

**Responsibilities:**
- Maintains double-entry ledger for all money flows.
- Enforces idempotency and exactly-once guarantees.
- Responds to Kafka debit/credit requests from Wagering and Settlement.

---

### **6. Event-Driven Services (Workflow & Integration Layer)**
**Purpose:** Coordinates cross-context workflows using Kafka and Outbox patterns.

**Components:**
- **Workflow Orchestrator** – Handles multi-leg / roll bets (`LegSettled → RollBetContinued → MultiLegBetCompleted`)
- **File Processing Service** – Ingests and publishes race cards and results.
- **Notification Service** – Sends updates via email, SMS, or webhook.
- **Web Publisher Service** – Broadcasts live odds and results via WebSocket/SSE.
- **Data Sync Service** – Synchronizes data to external systems.
- **Logging & Monitoring Service** – Collects domain and technical telemetry.

**Responsibilities:**
- Provides reliability and resilience through retries, DLQs, and idempotent consumers.
- Supports saga orchestration and event correlation.

---

## 🔗 Aggregate Relationships Overview

| Aggregate Root | Depends On | Relationship Type | Description |
|----------------|-------------|------------------|-------------|
| **Bet** | Event.Race, Pool.BetPool | Referential | Validates race and pool availability before acceptance. |
| **BetPool** | Settlement.SettlementBatch | Event-Driven | Feeds totals and results to Settlement. |
| **SettlementBatch** | Wallet.Transaction | Event-Driven | Publishes wallet credit events for payout. |
| **Wallet** | SettlementBatch | Event-Driven | Credits winnings via Kafka. |
| **Ticket** | Bet | Composition | Ticket aggregates accepted bets for user reference. |

---

## 🧩 Example Domain Event Flow

```
RaceOpened → BetPlaced → BetPoolUpdated → RaceResultPublished
→ DividendDeclared → BetSettled → WalletCredited
```

---

*Version 1.0 – Zero Project Tactical Context Map Documentation*
