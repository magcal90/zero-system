# System Context – Horse Race Betting (Zero Project)

## 1. Overview
This system is a **modernized horse racing betting platform** designed for Singapore Pools–style wagering.  
It enables customers to place bets on horse races, manages wagering pools, computes odds, and settles payouts.  
The system follows **Clean/Hexagonal Architecture** and **Domain-Driven Design (DDD)** principles, and is deployed as a set of independent microservices.

At its core, the system supports **totalisator betting**, where all bets of a given type are placed into a pool and winnings are distributed among successful bets, after deduction of taxes and commissions.

---

## 2. Domain Context
### Actors
- **Customer** – places bets via terminals or online channels.
- **Sales Terminal / Web App** – user interface for accepting bets and displaying results.
- **Account Operator** – manages user accounts and wallets.
- **Singapore Pools Operator** – oversees compliance and settlement.
- **Overseas Turf Clubs** – provide race events and results.

### Core Entities
- **Race / Event** – horse race conducted by external turf clubs.
- **Pool** – aggregated bets of the same type (Win, Place, Forecast, etc.).
- **Bet** – wager placed by a customer (may include banker, box, field, system, or roll methods).
- **Wallet** – holds customer funds and processes debits/credits.
- **Dividend** – calculated payout from pools.
- **Settlement** – process of finalizing race outcomes and distributing winnings.

### Key Events
- `RaceCreated`
- `BetPlaced`
- `PoolClosed`
- `DividendDeclared`
- `SettlementCompleted`
- `RefundIssued` (for explicit reject/void/refund outcomes, not for every stale timeout)

---

## 3. Scope & Boundaries
### In Scope
- Bet placement, validation, and pricing.
- Pool aggregation and odds calculation.
- Settlement of results and dividend distribution.
- Wallet and account management.
- Event publishing and notifications.
- Reporting and compliance auditing.

### Out of Scope
- Physical conduct of horse races (handled by overseas turf clubs).
- Race broadcasting and media operations.
- External payment gateways beyond defined wallet interfaces.

---

## 4. Business Rules Summary
- Supported bet types include: **Win, Place, Forecast, Place Forecast, Tierce, Trio, Quartet, Quadro, Triple Trio, Roll** (additional pools such as Evens & Odds or Double variants will be phased in later).
- **Non-starters (scratches)** follow product rules: single-leg products refund; multi-leg products substitute or roll stake/value forward as defined by the bet type.
- **Dead heats** (ties) require pool division rules as per game rules.
- **Commissions** vary by bet type (e.g., 18% or 25% for exotic bets).
- **Rule snapshots** are stored to ensure deterministic re-settlement.

---

## 5. Technical Context (High Level)
- **Architecture Style**: Clean / Hexagonal, DDD.
- **Core Microservices**:
  - Sale Terminal Service
  - Wagering Service
  - Bet Pool Service
  - Event Service
  - Event Info Service
  - Wallet Service
  - Settlement Service
  - Account Sale Service
- **Event-Driven Services**:
  - Event Processor
  - File Processing Service
  - Notification Service
  - Web Publisher Service
  - Workflow Orchestrator
  - Data Sync Service
  - Logging & Monitoring Service
- **Event Broker**: Apache Kafka.

---

## 6. Integration Context
- **External**:
  - Race results and starter info from overseas turf clubs.
  - Commingled pools with overseas totalisators.
- **Internal**:
  - Corporate LDAP for authentication.
  - Enterprise reporting systems (e.g., JasperReports).
  - Payment gateways for top-ups and withdrawals.

---

## 7. Constraints
- Must comply with **Singapore Pools Horse Race Betting Game Rules (effective June 2025)**.
- Must ensure **high availability** and support **failover/recovery**.
- Settlement must be **replayable** (via persisted rule snapshots).
- All transactions require **audit logging** for regulatory compliance.
- Security integration with **corporate identity and access management**.

---

## 8. Context Diagram
The following diagram illustrates the **actors, core services, event-driven services, and external systems**:

![System Context Diagram](./diagrams/context.png)
