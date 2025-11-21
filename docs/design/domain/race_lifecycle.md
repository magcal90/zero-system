# RACE-LIFECYCLE

This document describes the full lifecycle of a **Race** within the Event Service domain. It defines each state, its transitions, and the system events that drive those transitions.

---

## Overview
A Race transitions through several well-defined states from creation to archival. The Event Service acts as the system of record and publishes domain events (`RaceCreated`, `RaceOpened`, `RaceClosed`, `RaceResultPublished`, etc.) to notify other microservices (Wagering, Bet Pool, Settlement, and Event Info) of state changes.

See the companion diagram [`race-lifecycle-state-machine.puml`](docs/design/diagrams/domain/race_lifecycle_state_machine.puml) for a visual representation.

---

## Lifecycle States

### 1. **Scheduled**
**Description:** Race record exists but betting is not yet open. Pool definitions may be configured in `Draft` or `Inactive` state.

**Entry Event:** `RaceCreated`

**Key Actions:**
- Race metadata and scheduled time recorded.
- Pools initialized in `Draft` state.
- Race available for pre-display in terminals and online channels.

**Next States:** `Open`, `Cancelled`

---

### 2. **Open**
**Description:** Race is officially open for wagering. All related pools are active and accepting bets.

**Entry Event:** `RaceOpened` (often triggered by scheduled time or operator action)

**Key Actions:**
- Pools transition from `Draft` → `Active`.
- `event.race.opened` and `pool.activated` published.
- Wagering Service begins accepting bets for the race.
- Local caches updated in retail terminals and online displays.

**Next States:** `Closed`, `Cancelled`

---

### 3. **Closed**
**Description:** Race has jumped or been manually closed. No further bets are accepted. Pools are locked.

**Entry Event:** `RaceClosed`

**Key Actions:**
- Race status updated to `CLOSED`.
- Associated pools transition to `LOCKED`.
- Event Service emits `event.race.closed`.
- Wagering Service stops bet acceptance and compensates in-flight transactions (see `UC-002-CloseRace.md`).

**Next States:** `Resulted`, `Cancelled`

---

### 4. **Resulted**
**Description:** Official results have been received or imported from the race feed. Dividend computation begins.

**Entry Event:** `RaceResultPublished`

**Key Actions:**
- Settlement Service computes dividends for all pools.
- Event Info Service updates display with results and provisional dividends.
- Event Service publishes `race.resulted` or `dividend.declared` events.

**Next States:** `Settled`

---

### 5. **Settled**
**Description:** All bets for the race are settled and corresponding wallet or retail payouts are completed.

**Entry Event:** `AllPoolsSettled`

**Key Actions:**
- Settlement Service updates bets to `SETTLED`.
- Wallet Service applies credits for winning bets.
- Event Info Service updates payout results and race summary.

**Next States:** `Archived`

---

### 6. **Archived**
**Description:** Race data and settlements are complete. Records are archived for compliance and reporting.

**Entry Event:** `ArchiveComplete`

**Key Actions:**
- Race, pools, and related transactions archived.
- Retained for audit and historical analysis.
- All modifications disabled (immutable state).

**Next States:** *None*

---

### 7. **Cancelled**
**Description:** Race has been abandoned or voided before results are published.

**Entry Event:** `RaceAbandoned` or `RaceVoided`

**Key Actions:**
- Pools transition to `VOID`.
- Wagering Service triggers refunds for all affected tickets.
- Wallet Service processes refunds to customers.
- Event Info updates displays to show cancellation reason.

**Next States:** *None*

---

## Event Summary

| Event | Trigger Source | Target State | Description |
|--------|----------------|---------------|--------------|
| `RaceCreated` | Operator / File Feed | `Scheduled` | Initial creation of race and metadata. |
| `RaceOpened` | Operator / Scheduler | `Open` | Race now open for wagering. |
| `RaceClosed` | Scheduler / Operator | `Closed` | Betting locked at jump time. |
| `RaceResultPublished` | Result Feed / Operator | `Resulted` | Official results released. |
| `AllPoolsSettled` | Settlement Service | `Settled` | All pools fully settled. |
| `ArchiveComplete` | Back-office job | `Archived` | Data archived post-settlement. |
| `RaceAbandoned` | Operator / Feed | `Cancelled` | Race cancelled before result. |
| `RaceVoidedBeforeResult` | Operator | `Cancelled` | Race voided prior to results. |

---

## References
- [`race-lifecycle-state-machine.puml`](docs/design/diagrams/domain/race_lifecycle_state_machine.puml)
- [`UC-002-CloseRace.md`](docs/design/domain/usecases/UC-002-CloseRace.md)
- [`event-schema.md`](docs/architecture/event-schema.md)
- [`settlement-rules.md`](docs/rules/settlement-rules.md)
- [`bet-rules.md`](docs/design/domain/rules/bet-rules.md)
- [`pool-state.puml`](docs/design/diagrams/data/pool-state.puml)
