# Domain Design Notes (DDD + Clean Architecture)

## Why the first extraction failed
Bet rules are primarily in the **Appendix A1..A16** (Bet Types) plus the **Bet Combinations** appendix.
Your domain model must treat the Appendix as authoritative product logic.

## Suggested aggregates and value objects

### Event Service (system of record)
- `Meeting`, `Race`, `Runner` (including bracket group and scratch/non-starter status)
- active lifecycle contract: `RaceOpened` (see `docs/contracts/events/event-catalog.yaml`)
- additional lifecycle events (`RaceClosed`, `RunnerScratched`, `NonStarterDeclared`, `RaceResultPublished`, `RaceVoided`) are planned/non-canonical until cataloged

### Pool Service (tote engine)
- `Pool` (per race × betType, plus multi-leg pool definitions)
- maintains totals and favourite ranking
- publishes odds/projections and “pool closed” states

### Wagering Service
- `Ticket` (customer-facing) containing accepted `Bet`s
- `Bet` contains:
  - `betType` (WIN/PLA/FCT/...)
  - `betMethod` (STRAIGHT/BOX/BANKER/DBANKER/SYSTEM)
  - `inputSelection` (compressed)
  - `numCombinations`, `unitStake`, `totalStake`, `ruleSetVersion`

### Settlement Service
- `ResultingPolicy` (dividends) + `SettlementPolicy` (bet-level payouts)
- uses per-bet-type policies derived from rulebook appendices
- active contracts include `DividendDeclared` and `SettlementCompleted` (see `docs/contracts/events/event-catalog.yaml`)
- additional events (`BetSettled`, `RefundDeclared`, `JackpotCarriedForward`) are planned/non-canonical until cataloged

## “Don’t mix these”
- **Bet Type** (what pool is) != **Bet Method** (how selections expand)
- **Input selection** != **Expanded combinations**
- **Resulting** (pool-level dividends) != **Settlement** (bet-level payouts)

## Testing recommendation
Create golden vectors per bet type:
- non-starter scenarios
- dead heat scenarios (1st/2nd/3rd/4th)
- insufficient finisher scenarios
- unbacked winning selection scenarios
