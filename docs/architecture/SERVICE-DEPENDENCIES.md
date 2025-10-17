# SERVICE-DEPENDENCIES.md
### (with Database Dependencies)

> **Zero Project – Service and Database Dependency Matrix**  
> Illustrates microservice dependencies (API, event, and database), aligned with Clean/Hexagonal Architecture and DDD bounded contexts.

---

## 1) Data Ownership Principle

Each microservice **owns its database** — no other service writes to it directly.  
Inter-service data sharing is achieved via:
- **Events (Kafka)** → other services build **read-side projections**.
- **CQRS Read Models** → Event Info Service consolidates data from Event, Pool, and Settlement.
- **Foreign keys exist only within one service’s schema**, never across services.

---

## 2) Core Service Database Ownership

| Service | Database | Schema Owner | Primary Entities | Notes |
|----------|-----------|---------------|------------------|-------|
| **Event Service** | `eventdb` | `event_schema` | Race, Meeting, Horse, PoolDefinition, LifecycleState | Source of truth for races/pools lifecycle. |
| **Wagering Service** | `wageringdb` | `wagering_schema` | BetBatch, Bet, BetSelection, Ticket | Writes accepted bets, issues tickets; no direct wallet or pool writes. |
| **Bet Pool Service** | `pooldb` | `pool_schema` | Pool, PoolEntry, PoolLedger, PoolTotals | Aggregates bets by pool; performs pari-mutuel math. |
| **Settlement Service** | `settlementdb` | `settlement_schema` | Settlement, Dividend, PayoutRecord, RaceResult | Calculates and stores results and declared dividends. |
| **Wallet Service** | `walletdb` | `wallet_schema` | Wallet, TransactionLedger | Immutable double-entry ledger; used for debit/credit/refund. |
| **Account Sale Service** | `accountdb` | `account_schema` | Account, User, AccountActivity | Authentication and KYC data (corporate LDAP optional). |
| **Event Info Service** | `eventinfodb` | `eventinfo_schema` | RaceView, PoolView, ResultView | Read-only projections fed by Event, Pool, and Settlement topics. |
| **Sale Terminal Service** | `terminaldb` | `terminal_schema` | TerminalConfig, TransactionCache | Local offline caching for race and pool data. |
| **Workflow Orchestrator** | `workflowdb` | `workflow_schema` | MultiLegBet, WorkflowInstance, SagaState | Maintains roll bet and saga orchestration state. |
| **Logging & Monitoring Service** | `logdb` | `log_schema` | EventLog, ErrorLog, AuditTrail | Central observability and compliance logs. |

---

## 3) Database Interaction Patterns

| Pattern | Description | Example |
|----------|--------------|----------|
| **1. Local Ownership** | Each service persists its domain aggregates. | Wagering owns Bet and Ticket tables. |
| **2. Outbox Table** | Event publishing tied to DB transaction. | `wagering_outbox`, `settlement_outbox`, `wallet_outbox`. |
| **3. Read Model Projection** | Consuming Kafka events to build read-only tables. | Event Info Service maintains `race_view`, `pool_view`, `result_view`. |
| **4. Event Replay for Recovery** | Rebuild projections or reconcile discrepancies. | On replay, Event Info reconstructs its read models. |
| **5. Temporal Versioning** | History tables store changes for audit. | Settlement and Wallet keep versioned entries. |
| **6. Immutable Ledger** | No update/delete allowed; append-only. | Wallet transactions, Settlement snapshots. |

---

## 4) Cross-Service Data Flow (with Databases)

```plaintext
 [Event DB] ---> (Kafka: RaceOpened) ---> [Wagering DB]
                                          [Pool DB]
                                          [Terminal DB]
                                          [EventInfo DB]

 [Wagering DB] ---> (Kafka: BetAccepted) ---> [Pool DB]
                                              [Wallet DB]
                                              [EventInfo DB]

 [Pool DB] ---> (Kafka: PoolTotalsUpdated, PoolClosed) ---> [Settlement DB]
                                                            [EventInfo DB]

 [Settlement DB] ---> (Kafka: DividendDeclared, RaceResultPublished)
                                           ---> [Wallet DB]
                                           ---> [EventInfo DB]

 [Wallet DB] ---> (Kafka: TransactionPosted)
                                     ---> [DataSync DB]
                                     ---> [Audit DB]
```

---

## 5) Example Table Relationships (by Service)

### 🐎 Event Service (`eventdb`)
```text
meeting(meeting_id PK)
race(race_id PK, meeting_id FK, status, local_start_time, operator_start_time)
horse(horse_id PK, name, trainer, jockey)
starter(starter_id PK, race_id FK, horse_id FK, barrier, bracket_no)
pool_definition(pool_def_id PK, race_id FK, type, status)
```

### 🎟️ Wagering Service (`wageringdb`)
```text
bet_batch(batch_id PK, source_channel, created_at)
bet(bet_id PK, batch_id FK, account_id, pool_id, stake, status)
bet_selection(selection_id PK, bet_id FK, masks JSONB, order_no)
ticket(ticket_id PK, account_id, issue_time)
```

### 🧮 Bet Pool Service (`pooldb`)
```text
pool(pool_id PK, race_id, bet_type, status, commission_rate, total_gross)
pool_entry(pool_entry_id PK, pool_id FK, selection_mask, total_units)
pool_ledger(ledger_id PK, pool_id FK, bet_id, units, stake)
```

### 💰 Wallet Service (`walletdb`)
```text
wallet(wallet_id PK, account_id, balance, currency)
transaction(transaction_id PK, wallet_id FK, type, amount, balance_after, reference_id, created_at)
wallet_outbox(outbox_id PK, event_type, payload, published_flag)
```

### 🏁 Settlement Service (`settlementdb`)
```text
settlement(settlement_id PK, pool_id, race_id, status, result_json)
dividend(dividend_id PK, settlement_id FK, combination_mask, dividend_value)
payout_record(payout_id PK, bet_id, amount, wallet_transaction_id)
settlement_outbox(outbox_id PK, event_type, payload, published_flag)
```

### 🪙 Account Sale Service (`accountdb`)
```text
account(account_id PK, username, wallet_id, status)
user(user_id PK, account_id FK, email, ldap_dn, role)
account_activity(activity_id PK, account_id, type, created_at)
```

### 🧭 Workflow Orchestrator (`workflowdb`)
```text
multileg_bet(multileg_id PK, account_id, status, current_leg, total_legs)
workflow_instance(instance_id PK, saga_type, correlation_id, state_json)
workflow_outbox(outbox_id PK, event_type, payload, published_flag)
```

---

## 6) Event Info Service (Read-Only Aggregation)

**eventinfodb** acts as **CQRS query model**, populated by Kafka consumers:

| View | Source Events | Columns |
|------|----------------|----------|
| `race_view` | `RaceCreated`, `RaceOpened`, `RaceClosed`, `RaceResultPublished` | race_id, status, start_time, meeting_name |
| `pool_view` | `PoolActivated`, `PoolClosed`, `PoolTotalsUpdated` | pool_id, total_gross, commission_rate, bet_type |
| `result_view` | `DividendDeclared`, `RaceResultPublished` | race_id, dividend_table JSON |

All are **denormalized views** for performance — updated asynchronously.

---

## 7) Database Communication Policies

| Rule | Description |
|------|--------------|
| **No cross-service DB joins** | All integrations via events or APIs. |
| **Outbox-first publishing** | Events only published after successful DB commit. |
| **Immutable transaction logs** | Settlement and Wallet enforce append-only ledgers. |
| **Read replicas allowed** | Event Info and Analytics can use replicas for reporting. |
| **Data retention policy** | Historical records archived to S3 every N months. |
| **Encryption at rest** | AES-256 for data, TLS for connections. |

---

## 8) PlantUML – Service + DB Dependencies

```plantuml
@startuml
skinparam componentStyle rectangle
skinparam roundcorner 10

[Sale Terminal Service] --> [Wagering Service]
[Wagering Service] --> [Wallet Service]
[Wagering Service] --> [Bet Pool Service]
[Wagering Service] --> [Event Service]
[Bet Pool Service] --> [Settlement Service]
[Settlement Service] --> [Wallet Service]
[Settlement Service] --> [Event Info Service]
[Event Info Service] --> [Web Publisher Service]
[Workflow Orchestrator] --> [Wagering Service]

database "eventdb" as EVENT
database "wageringdb" as WAGER
database "pooldb" as POOL
database "settlementdb" as SETL
database "walletdb" as WALLET
database "eventinfodb" as INFO
database "workflowdb" as FLOW

[Event Service] - [EVENT]
[Wagering Service] - [WAGER]
[Bet Pool Service] - [POOL]
[Settlement Service] - [SETL]
[Wallet Service] - [WALLET]
[Event Info Service] - [INFO]
[Workflow Orchestrator] - [FLOW]
@enduml
```

---

## 9) Data Lineage (End-to-End Example)

**Use Case: Race Settlement → Wallet Credit**

```plaintext
[Settlement DB]
  Settlement → DividendDeclared event
        ↓
Kafka topic `DividendDeclared`
        ↓
[Wallet DB]
  + creates Transaction(CREDIT)
  + balance_after updated
        ↓
Kafka topic `WalletTransactionCreated`
        ↓
[Event Info DB]
  Updates result_view(race_id, dividends)
        ↓
[Notification Service]
  Sends payout confirmation to customer
```

---

## 10) Summary — Design Intent

✅ **Each service owns its DB** — enforces clean boundaries.  
✅ **All cross-service dependencies go through events.**  
✅ **Event Info** serves as **read-only aggregation layer** for customer displays.  
✅ **Wallet and Settlement** form immutable ledgers for audit compliance.  
✅ **Scalable for 3-site Active-Active deployment** (via database replication and partitioned Kafka topics).  
