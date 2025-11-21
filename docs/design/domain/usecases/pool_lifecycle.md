# POOL-LIFECYCLE

This document describes the full lifecycle of a **Betting Pool** in the Event and Pool Services domain. It defines the key states, transitions, and events involved from pool creation through settlement and archival.

---

## Overview
A Pool represents the collection of bets placed on a particular outcome type (e.g., WIN, PLACE, FORECAST) within a race. The Pool Service manages its lifecycle, ensuring the pool is opened, locked, and settled in accordance with the race status and tote rules.

Each Pool state transition emits domain events to inform dependent services such as Wagering, Settlement, and Event Info. The lifecycle follows the state machine diagram in [`pool-state.puml`](docs/design/diagrams/data/pool-state.puml).

---

## Lifecycle States

### 1. **Draft**
**Description:** Pool definition has been created but wagering is not yet allowed.

**Entry Event:** `PoolDefinitionCreated`

**Key Actions:**
- Pool configuration persisted in database.
- Parameters such as pool type, commission rate, and selection count defined.
- Awaiting race opening.

**Next States:** `Active`, `Cancelled`

---

### 2. **Active**
**Description:** Pool is open and accepting bets. Wagering Service places bets into the pool ledger.

**Entry Event:** `PoolActivated` or `RaceOpened`

**Key Actions:**
- Pool state set to `ACTIVE`.
- Event Service emits `pool.activated` or `event.race.opened`.
- Bet acceptance enabled for corresponding pool.
- Kafka `bet.accepted` events increment pool totals in near real-time.

**Next States:** `Locked`, `Cancelled`

---

### 3. **Locked**
**Description:** Pool is closed for betting when the race jumps or operator manually locks it.

**Entry Event:** `RaceClosed` or `PoolLocked`

**Key Actions:**
- Pool totals frozen; no new bets accepted.
- Bet Pool Service publishes `pool.locked`.
- Settlement preparation begins (dividend calculations pending results).
- Wagering Service rejects further `PlaceBet` requests for the race.

**Next States:** `Resulted`, `Cancelled`

---

### 4. **Resulted**
**Description:** Pool has official race results and dividends computed.

**Entry Event:** `DividendDeclared` or `RaceResultPublished`

**Key Actions:**
- Settlement Service computes dividend per winning combination.
- Pool Service marks dividends as declared.
- `dividend.declared` and `race.resulted` events published.
- Event Info Service updates public results and payout projections.

**Next States:** `Settled`

---

### 5. **Settled**
**Description:** All bets in the pool have been fully processed, with payouts completed.

**Entry Event:** `AllBetsSettled`

**Key Actions:**
- Settlement Service finalizes payout transactions.
- Wallet Service credits winning accounts.
- Pool totals reconciled for audit.

**Next States:** `Archived`

---

### 6. **Archived**
**Description:** Pool and related data are archived for compliance and historical reporting.

**Entry Event:** `ArchiveComplete`

**Key Actions:**
- Pool data moved to long-term storage.
- Immutable; only available for query and reporting.

**Next States:** *None*

---

### 7. **Cancelled**
**Description:** Pool has been voided or abandoned due to race cancellation or technical issues.

**Entry Event:** `RaceAbandoned`, `PoolVoided`

**Key Actions:**
- Pool state updated to `CANCELLED` or `VOID`.
- Refunds processed for all bets in the pool.
- Wallet Service credits refunds to affected accounts.
- Event Info Service updates displays accordingly.

**Next States:** *None*

---

## Event Summary

| Event | Trigger Source | Target State | Description |
|--------|----------------|---------------|--------------|
| `PoolDefinitionCreated` | Operator / Import | `Draft` | Initial pool setup. |
| `PoolActivated` | Event Service / RaceOpened | `Active` | Pool open for wagering. |
| `PoolLocked` | Event Service / RaceClosed | `Locked` | Betting locked. |
| `DividendDeclared` | Settlement Service | `Resulted` | Dividends computed. |
| `AllBetsSettled` | Settlement Service | `Settled` | Bets fully paid. |
| `ArchiveComplete` | Back-office process | `Archived` | Pool archived. |
| `PoolVoided` | Operator / RaceAbandoned | `Cancelled` | Pool cancelled or voided. |

---

## References
- [`pool-state.puml`](docs/design/diagrams/data/pool-state.puml)
- [`race_lifecycle.md`](docs/design/domain/race_lifecycle.md)
- [`UC-002-CloseRace.md`](docs/design/domain/usecases/UC-002-CloseRace.md)
- [`event-schema.md`](docs/architecture/event-schema.md)
- [`settlement-rules.md`](docs/design/domain/rules/settlement-rules.md)
- [`bet-rules.md`](docs/design/domain/rules/bet-rules.md)
