# Database Architecture

This document describes the database layer of the Zero Project Horse Racing System.  
It covers storage technologies, design principles, and cloud-native considerations.

---

## 1. Principles
- **Polyglot persistence** → choose the right store per domain:
    - **Relational DB (Oracle/Postgres)** for transactional consistency (bets, wallets, settlements).
    - **In-memory store (Redis)** for odds, real-time updates, caching.
    - **Object storage (S3 / MinIO)** for race files, settlement reports.
- **Normalized schemas** for core entities (Bet, Pool, Wallet).
- **Event sourcing support** → immutable event logs in Kafka + DB snapshots.
- **Replayability** → Settlement recalculations supported via rule snapshots.

---

## 2. Core Schemas

### Betting
- **BET**
    - `betId` (PK)
    - `customerId`
    - `raceId`
    - `poolType`
    - `selections` (canonical form)
    - `stakeAmount`
    - `status` (accepted, rejected, settled)
    - `ruleSnapshotId`

- **POOL**
    - `poolId` (PK)
    - `raceId`
    - `poolType`
    - `totalAmount`
    - `oddsSnapshot` (JSON/BLOB for fast odds updates)

### Wallet
- **WALLET**
    - `walletId` (PK)
    - `customerId`
    - `balance`
    - `currency`
- Materialized in service as tables `wallets` & `wallet_transactions` via Spring Data JPA.

- **TRANSACTION**
    - `txnId` (PK)
    - `walletId`
    - `type` (debit, credit, refund)
    - `amount`
    - `timestamp`
    - `correlationId` (link to bet/settlement event)

### Settlement
- **DIVIDEND**
    - `dividendId` (PK)
    - `raceId`
    - `poolType`
    - `selection`
    - `dividendAmount`

- **SETTLEMENT**
    - `settlementId` (PK)
    - `raceId`
    - `status` (pending, completed, failed)
    - `payoutsProcessed`

---

## 3. Cloud-Native Aspects
- **Deployment**:
    - Oracle/Postgres in HA mode (Primary/Standby, replication).
    - Redis Cluster for odds caching.
- **Backups**:
    - Daily snapshots to object storage.
    - PITR (Point-in-time recovery) enabled.
- **Sharding**:
    - Bets and transactions partitioned by race date for scalability.
- **Observability**:
    - Query metrics exported (pgExporter, Oracle AWR).

---

## 4. Integration
- Database writes triggered by **REST/gRPC APIs** (Wagering, Wallet).
- **Kafka events** are also persisted to DB for replayability.
- **Event Outbox Pattern** → transactions write both to DB and outbox; Kafka consumer publishes reliably.

---

## 5. Outbox Pattern
Used for reliable event publishing across all services.

### Table Definition
```sql
CREATE TABLE outbox_events (
  id UUID PRIMARY KEY,
  aggregate_type VARCHAR(50),
  aggregate_id VARCHAR(50),
  payload JSONB,
  published BOOLEAN DEFAULT FALSE,
  created_at TIMESTAMP
);
```

## 5. References
- [ARCHITECTURE.md](docs/architecture/ARCHITECTURE.md) – overall system design.
- [CLOUD-NATIVE.md](docs/design/architecture/CLOUD-NATIVE.md) – deployment and scaling.
- [bet-rules.yaml](docs/design/domain/rules/bet-rules.yaml) – rules snapshots linked to bets.
- [event-schema.md](docs/architecture/event-schema.md) – event contracts.  
- [infrastructure.md](docs/design/shared/infrastructure.md) for standard auto-config integration.
