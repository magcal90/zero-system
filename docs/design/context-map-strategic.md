# Zero Project – Strategic Context Map

This document provides a **strategic view** of the Zero Project’s bounded contexts, their **upstream/downstream relationships**, and **integration patterns** (Customer–Supplier, Conformist, Anticorruption Layer, Shared Kernel).

It complements the visual diagram in  
[`context-map-strategic.puml`](./context-map-strategic.puml).

---

## 🧭 Overview

The Zero Project follows **Domain-Driven Design (DDD)** and **Clean Architecture** principles, structuring the system into autonomous bounded contexts, each responsible for a specific business capability.

Core principle:
> "Model boundaries reflect business ownership, not technology layers."

### Strategic Flow
```
Event → Wagering → Pool → Settlement → Wallet → Account
```
Kafka-based **Event-Driven Services** form the asynchronous backbone, connecting all contexts through domain events, sagas, and outbox mechanisms.

---

## ⚙️ Bounded Contexts and Relationships

### **1. Event Bounded Context**
**Services:** `Event Service`, `Event Info Service`  
**Role:** *System of Record* for races, meetings, horses, and pools.

- **Upstream** context for almost every domain.
- Publishes lifecycle events: `RaceOpened`, `RaceClosed`, `RaceResultPublished`.
- **Integration Pattern:** `Conformist` — downstream services subscribe and conform to published schemas.
- **Downstreams:** Wagering, Pool, Settlement, Event Info.

---

### **2. Wagering Bounded Context**
**Services:** `Sale Terminal Service`, `Retail Wagering Service`, `Online Wagering Service`  
**Role:** *Bet intake and orchestration*.

- Validates pools and races against `Event`.
- Registers bets into `Pool`.
- Coordinates with `Wallet` via saga for debit/refund flows.
- **Upstream:** Event (Conformist)
- **Downstream:** Pool (Customer–Supplier), Wallet (Customer–Supplier)
- **Integration Pattern:**
    - Uses **Anticorruption Layer (ACL)** for legacy Event schema.
    - Acts as **Customer** to both Pool and Wallet contexts.

---

### **3. Pool Bounded Context**
**Service:** `Bet Pool Service`  
**Role:** *Aggregates bets and computes pool totals/odds.*

- Receives bets from Wagering.
- Publishes totals and estimated dividends.
- Feeds results to Settlement.
- **Upstream:** Event (race status)
- **Downstream:** Settlement (Conformist)
- **Integration Pattern:** `Conformist` — Wagering aligns with Pool domain model for bet acceptance.

---

### **4. Settlement Bounded Context**
**Service:** `Settlement Service`  
**Role:** *Dividends computation and payout settlement.*

- Consumes race results from Event and pool totals from Pool.
- Applies tote rules (dead-heats, voids, carryovers).
- Publishes:
    - `RaceResultPublished`
    - `DividendDeclared`
    - `BetSettled`
- **Upstream:** Pool, Event
- **Downstream:** Wallet
- **Integration Pattern:** `Anticorruption Layer` — isolates internal rule engine from upstream schema variations.

---

### **5. Account & Wallet Bounded Context**
**Services:** `Account Sale Service`, `Wallet Service`  
**Role:** *Account management and financial ledger.*

- Provides wallet debit/credit and immutable transaction history.
- Exposes Kafka commands: `WalletDebitRequested`, `WalletCredited`.
- Supports online and retail channels.
- **Integration Pattern:** `Customer–Supplier`
    - Wagering = Customer
    - Wallet = Supplier
- Settlement credits winnings through the same event contracts.

---

### **6. Event-Driven Services (Asynchronous Backbone)**
**Services:**
- `Workflow Orchestrator`
- `File Processing Service`
- `Notification Service`
- `Web Publisher Service`
- `Data Sync Service`
- `Logging & Monitoring Service`

**Role:** Cross-cutting asynchronous coordination using Kafka.

- Implements Sagas and Outbox pattern.
- Triggers workflows such as:
    - Multi-leg / roll bet orchestration
    - File ingestion (race cards, results)
    - Notifications (email, SMS, webhook)
    - Web publication of live odds/results
- **Integration Pattern:** `Shared Kernel` — all bounded contexts share a common event vocabulary.

---

## 🔀 Relationship Summary

| Source Context | Target Context | Relationship Type | Integration Pattern | Description |
|-----------------|----------------|------------------|---------------------|--------------|
| **Event** | Wagering, Pool, Settlement | Upstream → Downstream | Conformist | Event publishes authoritative lifecycle events. |
| **Wagering** | Pool | Customer → Supplier | Customer–Supplier | Wagering requests Pool registration and odds data. |
| **Wagering** | Wallet | Customer → Supplier | Customer–Supplier | Wallet handles debit/credit through event contracts. |
| **Pool** | Settlement | Upstream → Downstream | Conformist | Pool results drive Settlement calculations. |
| **Settlement** | Wallet | Downstream → Upstream | Customer–Supplier | Settlement triggers Wallet credit events. |
| **Settlement** | Event | Downstream → Upstream | Anticorruption Layer | Settlement publishes clean, stable result schemas. |
| **Event-Driven Backbone** | All | Bidirectional | Shared Kernel | Provides Kafka infrastructure and shared domain event vocabulary. |

---

## 🧱 Design Implications

- **Stable Upstream Contracts:** Event and Pool schemas must be versioned carefully; downstreams conform to avoid cascading refactors.
- **Isolation via ACL:** Settlement uses ACLs to decouple from external event structures.
- **Customer–Supplier Negotiations:** Wagering defines functional contracts with Wallet and Pool for operational clarity.
- **Shared Kernel Governance:** Kafka contracts are governed under `docs/contracts/events/`; `common-proto` remains only for approved gRPC protobufs and tracked legacy compatibility.

---

## 📎 References
- [`context-map-strategic.puml`](./context-map-strategic.puml)
- [`WAGERING-SERVICE.md`](../services/WAGERING-SERVICE.md)
- [`SETTLEMENT-SERVICE.md`](../services/SETTLEMENT-SERVICE.md)
- [`WALLET-SERVICE.md`](../services/WALLET-SERVICE.md)
- [`ADR-004-RollBet-Orchestration.md`](../adr/ADR-004-RollBet-Orchestration.md)
- [`placeBet-saga.md`](../events/flows/placeBet-saga.md)

---

*Version 1.0 – Zero Project Strategic Context Map Documentation*
