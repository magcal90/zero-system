# Zero Project – Settlement Event Flow

## 1. Overview
This document describes how betting, event, and settlement–related events
propagate through the Zero Project system.  
It complements the diagrams:
- `settlement-sequence.puml`
- `settlement-data-lifecycle.puml`
- `settlement-component.puml`

---

## 2. High-Level Event Chain

| Stage | Trigger | Source Service | Event Topic | Consumer(s) | Purpose |
|--------|----------|----------------|--------------|--------------|----------|
| **1. Bet accepted** | PlaceBet() API | Bet Pool Service | `bet.registered` | Settlement Service | Build projection entry |
| **2. Bet cancelled** | Race void / withdrawal | Bet Pool Service | `bet.cancelled` | Settlement Service | Mark projection invalid |
| **3. Race result declared** | “All Clear” / manual result entry | Event Service | `race.result` | Settlement Service | Trigger settlement job |
| **4. Bets settled** | Batch job complete | Settlement Service | `bet.settled` | Wallet Service, Event Info Service | Credit wallets, publish results |
| **5. Reconciliation** | Nightly batch | Settlement & Pool | (internal API) | Ops dashboards | Detect drift and missing events |
| **6. Archival** | Scheduled job | Settlement Service | — | Archive store | Offload settled data |

---

## 3. Detailed Flow

### 3.1 Bet Registration
1. **Wagering Service** validates and submits the bet to **Bet Pool Service**.
2. Bet Pool Service persists it, commits a transaction, and writes an Outbox record.
3. Outbox publisher emits `BetRegistered` → topic **`bet.registered`**.
4. **Settlement Service** consumes it and upserts into `bet_projection`.
5. Projection table now contains:
    - `betId`, `raceId`, `poolId`, `stake`, `selections`, `status='ACCEPTED'`.

### 3.2 Bet Cancellation (if any)
1. Pool Service detects cancellation or abandonment.
2. Emits `BetCancelled` → topic **`bet.cancelled`**.
3. Settlement Service marks the same `betId` as `INVALID` or deletes it.

### 3.3 Race Result Publication
1. **Event Service** receives official results.
2. Publishes `RaceResultPublished` → topic **`race.result`** with `raceId`, outcome, and rule set version.
3. **Settlement Service** consumes it and launches `SettleRaceJob` (Spring Batch):
    - Reader → load accepted bets for raceId.
    - Processor → compute payout.
    - Writer → update status + ledger + emit `BetSettled`.

### 3.4 Settlement and Wallet Credit
1. Each settled bet produces a `BetSettled` event → topic **`bet.settled`**.
2. **Wallet Service** consumes `BetSettled` and credits wallet idempotently.
3. **Event Info Service** consumes the same to update public results APIs.

### 3.5 Reconciliation
1. Nightly job in **Settlement** queries **Bet Pool** via API (`/reconcile/race/:id`).
2. Compares counts, stake totals, and hashes.
3. Drift reports (if any) are logged and alerted to Ops.

### 3.6 Archival
1. After 90 days, **Archive Job** exports `SETTLED` bets to Parquet/CSV in S3 or DW.
2. Purges rows from live `bet_projection` once archive is confirmed.
3. Kafka retains immutable events for replay or rebuild.

---

## 4. Kafka Topics Summary

| Topic | Key | Publisher | Subscribers | Description |
|--------|-----|------------|--------------|--------------|
| `bet.registered` | `betId` | Bet Pool | Settlement | Accepted bets |
| `bet.cancelled` | `betId` | Bet Pool | Settlement | Cancelled bets |
| `race.result` | `raceId` | Event | Settlement | Race outcome trigger |
| `bet.settled` | `betId` | Settlement | Wallet, Event Info | Final payouts |
| (optional) `reconcile.report` | `raceId` | Settlement | Ops | Drift reports |

Each topic uses **Outbox pattern** for exactly-once delivery, and consumers are idempotent via `eventId` + `version`.

---

## 5. Error Handling & Recovery

| Scenario | Detection | Recovery |
|-----------|------------|-----------|
| Missed bet events | Consumer lag monitor | Replay Kafka partition from stored offset |
| Duplicate bet events | Upsert w/ eventVersion check | Idempotent |
| Late race results | Batch scheduler | Deferred settlement run |
| Wallet credit failure | Dead-letter topic `bet.settled.dlq` | Manual retry job |
| Drift between Pool & Settlement | Reconciliation job | Manual replay or correction |

---

## 6. Event Ordering & Versioning
- Every event carries:
    - `eventId` (UUID)
    - `eventVersion` (monotonic per betId)
    - `occurredAt` (UTC timestamp)
- Consumers ignore out-of-order or stale events.
- Kafka partitions by logical key (`betId` or `raceId`) to maintain ordering guarantees.

---

## 7. Observability
- **Metrics:** settlement lag (race result → first BetSettled), Kafka lag, throughput, reconciliation drift.
- **Logs:** correlation by `betId` and `raceId`.
- **Dashboards:** show races waiting settlement, total payouts, and audit events.

---

## 8. Retention & Replay
- Kafka retention: 7–30 days for hot topics; compacted for long-term audit.
- Historical rebuild:
    1. Reset consumer offsets or replay archive.
    2. Rebuild projection from `bet.registered`.
    3. Re-run settlement batch.

---

## 9. Key Takeaways
- **Bet Pool Service** = source of truth.
- **Settlement Service** = authoritative for payouts.
- **Wallet Service** = final money ledger.
- Events ensure *eventual consistency* across services with full replayability.

---

**End of File – event-flow.md**
