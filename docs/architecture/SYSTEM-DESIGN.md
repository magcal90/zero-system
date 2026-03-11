# SYSTEM-DESIGN.md

> Clean, hexagonal, and boring-on-purpose. Production-grade rails for a high-throughput pari-mutuel horse-race betting platform.

---

## 1) Context & Objectives

This system accepts horse-race bets, forms pari-mutuel pools, determines dividends from official results (including dead heats, voids, scratches, and bracketed starters), and pays out winnings, while meeting strict auditability, compliance, and uptime requirements.

### Goals
- Accurate, deterministic pool accounting and dividend computation.
- Fault-tolerant ingest of race cards, runners, scratches, track updates, objections, all-clear, results, zones/meetings.
- Latency targets that keep price/estimates fresh during live bet windows.
- Full audit trail and reproducible settlements.
- Clean/Hexagonal/DDD: business rules isolated from I/O.

### Non-Goals
- On-prem odds trading or fixed-odds market making.
- Video streaming and tote board rendering (exposed via separate UIs).

---

## 2) Requirements (functional, distilled)

- **Bet types** (Win, Place, Evens/Odds, Forecast/Place Forecast, Tierce, Trio, Quartet, Quadro, Double, Double Forecast, Double Trio, Triple Trio, Six Up, All Up, Roll). Bet availability depends on race/leg starter counts and rules (e.g., Win/Place disabled below minimum starters).
- **Methods**: banker, box, field, system, lucky/computer pick; expand to atomic combinations and unit/flexi units.
- **Starters/Brackets**: multiple horses may share a starter number (“bracketed starters”). Bets may target bracket numbers.
- **Scratches & Non-Starters**: single-leg products refund scratched selections; multi-leg products substitute favourites or roll value forward per bet-type rule.
- **Dead heats**: allocate pool using rule-specific partitions by finishing ties (1st/2nd/3rd/4th) and by bet type.
- **Insufficient finishers / void races / re-runs**: bet-type-specific handling; may refund, re-allocate, or void.
- **Pool math**: pari-mutuel with tax/commission deductions; unbacked outcomes roll to defined successors/jackpots per zone/meeting.
- **Commingling**: support local pools, outbound to partner totalisators, inbound third-party pools; decouple or abandon gracefully if links fail.
- **Settlement finality**: settle on official result once “all-clear” given; subsequent inquiries don’t disturb settlement (except explicit error/miscalculation correction flow).
- **Unit bet & flexibet**: configure per bet type; winnings proportional to units; rounding policy configurable.
- **Limits**: max bets per pool, stake min/max, channel availability by race.

---

## 3) Architecture Overview (Clean/Hexagonal + DDD)

### High-Level Components
- **Race Ingestion Service (RIS)** – consumes official race cards, runners, brackets, scratches, track updates, objections, all-clear, results, zones/meetings. Validates and publishes domain events.
- **Bet Gateway (BGW)** – channel-agnostic API for bet submission/quotation; expands composite bet methods to atomic **Combinations** and returns stake breakdown.
- **Pool & Dividend Engine (PDE)** – authoritative pool ledger per bet type/race/leg; applies tax/commission; computes dividends per official results and bet-type rules.
- **Settlement Orchestrator (SETL)** – coordinates result availability → close pools → compute → post payouts → handle corrections/jackpots/carry-forwards.
- **Wallet & Payments (WAL)** – stakes, reserve, refunds, payouts, reconciliations.
- **Commingling Bridge (CBR)** – connectors for outbound/inbound tote protocols; handles decoupling/abandonment fallbacks.
- **Risk & Limits (RLM)** – per-account/per-race stake caps, channel throttles, AML/RT monitoring hooks.
- **Audit & Reporting (ADR)** – immutable ledger projections, regulatory extracts, explainability snapshots.
- **Backoffice Console (BOC)** – ops dashboard: pool health, incident flags, manual corrections (guard-railed).

### Clean Boundaries (Ports/Adapters)
- **Ports (Domain)**: `PlaceBet`, `QuoteBet`, `ClosePool`, `RecordScratch`, `RecordResult`, `ComputeDividend`, `PostPayout`, `DeclareCorrection`, `CarryForwardJackpot`, `SubstituteFavourite`, `Refund`.
- **Adapters (Infrastructure)**:
   - HTTP/gRPC for channels (web, mobile, retail POS).
   - Kafka/Pulsar topics for race data, bet events, results, objections.
   - DB adapters for OLTP store (PostgreSQL) and append-only event store (Kafka + compacted topic or EventStoreDB).
   - Partner tote protocols (CBR).
   - Payments rails (card, bank giro, retail cashier).

---

## 4) Domain Model (DDD)

### Aggregates
- **Race**(raceId, meeting, zone, status, starters[], brackets[], favouriteRankings, minStartersPerBetType): owns lifecycle; raises `StarterBracketed`, `HorseScratched`, `RaceVoided`, `AllClearGiven`, `OfficialResultRecorded`.
- **Bet**(betId, accountId, betType, method, legs[], combinations[], unit, flexi, stake, channel, status): immutable after acceptance; expansions stored.
- **Pool**(poolId = betType+race/legs, state, totalStakeGross, netStake, commissionRate, taxRate, jackpotCarryIn, entriesByCombination, roundingPolicy): emits `PoolClosed`, `DividendComputed`, `CarryForwardDeclared`.
- **Settlement**(settlementId, poolId, result, winningCombinations[], dividendPerUnit, rounding): emits `PayoutPosted`, `CorrectionDeclared`.
- **Wallet**(accountId, balance, reserved, transactions[]).

### Value Objects
- **Combination** – normalized atomic selection (e.g., Trio: {s1,s2,s3} unordered; Tierce: ordered triplet; Double: leg1, leg2).
- **Favourite** – tie-break per rule when equal stakes; lower horse number wins tie.
- **BracketedStarter** – maps starter number → horseIds[] for selection semantics.

---

## 5) Critical Workflows

### 5.1 Place Bet
1. BGW validates bet window open and bet type availability (min starters per type).
2. Expand **method** (banker/box/field/system) into atomic combinations; compute unit/flexi stakes; present quote.
3. Reserve funds in WAL; persist Bet; post `BetAccepted` event.
4. PDE appends stake to **Pool** entries (combination counters).
5. On scratch updates, apply the product rule: single-leg refund, multi-leg favourite substitution, or roll-forward handling.

### 5.2 Close & Settle Pool
1. On off-time or “betting closed”, freeze Pool.
2. On **All-Clear**: compute winners using official results; derive dead-heat enumerations per bet type; compute **net pool = gross − tax − commission**; partition across winning selections; divide by units; apply rounding policy; produce dividend per unit.
3. Handle **unbacked** winners per rule.
4. Post payouts to WAL; emit immutable **Settlement Snapshot**.
5. If **correction** later: issue `RevisedDividend`, pay delta or recover per rule.

### 5.3 Commingling Modes
- **Outbound**: Local investments transmitted; overseas tote returns official dividend; system pays as conveyed. Failover to de-coupled local pool if transmission breaks before close.
- **Inbound**: Third-party pools ingested; pay per local rules if not transmitted back.

---

## 6) Algorithms (deterministic, per bet type)

All algorithms are pure functions within the **Domain Core**:

- **Favourite Substitution**
- **Dead-Heat Partitioning**
- **Unbacked Handling**
- **Rounding**
- **Jackpot/Carry-Forward**

---

## 7) Storage & Data

### Datastores
- **Event Store**: Kafka topics (or EventStoreDB) for `Race*`, `Bet*`, `Pool*`, `Settlement*`, `Wallet*`.
- **Operational DB (OLTP)**: PostgreSQL for query-optimized projections (bets, pools, wallets, limits, user profiles).
- **Analytics Lake**: S3/Parquet with Iceberg/Hudi for compliance/audit and BI.

### Key Tables (projections)
- `races`, `starters`, `brackets`, `race_status`
- `bets`, `bet_combinations` (expanded)
- `pools` (by betType+event), `pool_entries` (combination → units)
- `settlements`, `dividends` (per combination), `carry_forwards`
- `wallet_transactions` (double-entry, idempotent)

---

## 8) Interfaces (Ports)

### Public API (simplified)
- `POST /v1/bets/quote` – validate & expand; returns combinations, unit/flexi breakdown.
- `POST /v1/bets` – place bet; idempotency key; returns betId, reserved amount.
- `GET /v1/pools/{poolId}/estimate` – estimated dividends (non-binding).
- `GET /v1/settlements/{poolId}` – official dividend table after all-clear.
- `POST /v1/wallet/withdraw|deposit`
- Admin: `POST /admin/results`, `POST /admin/scratch`, `POST /admin/corrections`, `POST /admin/carry-forward`.

All read models are **CQRS projections**; write-side uses commands/events.

---

## 9) Scaling, Reliability & SLAs

- **Throughput**: partition by `poolId`.
- **Latency**: p99 < 150 ms.
- **Consistency**: strong on writes; eventual on projections.
- **HA/DR**: multi-AZ; RPO ≤ 5s; RTO ≤ 15m.
- **Backpressure**: throttles; rate limits.
- **Kill-switches**: per bet type/race.

---

## 10) Observability & Audit

- **Structured events** with causation/correlation IDs.
- **Determinism proofs**.
- **Metrics**.
- **Audit trails**.

---

## 11) Security & Compliance

- **PII** segregation.
- **Policy**: stake limits, AML.
- **Tamper-evidence**.
- **Least privilege**.

---

## 12) Testing Strategy

- **Rulebooks as Executable Specs**.
- **Golden files**.
- **Replay harness**.
- **Fault injection**.

---

## 13) Deployment Topology

- **Services** in Kubernetes.
- **Streams**: Kafka topics per pool.
- **Secrets**: Vault.
- **Infra as Code**: Terraform, GitOps.

---

## 14) Open Questions / Decisions

- Rounding policy per bet type.
- Favourite determination cut-off timestamp.
- Zone/meeting carry-forward routing table.

---

## 15) References

- Clean Architecture principles.
- Official horse-race betting game rules.

---

## Appendix A) Domain Pseudocode

```text
function computeDividends(pool, officialResult, rulebook):
  winners = rulebook.enumerateWinners(pool.betType, officialResult, pool.brackets)
  winnersAdjusted = rulebook.handleUnbacked(pool.betType, winners, pool.entries)
  net = (pool.gross - tax(pool) - commission(pool))
  partitions = rulebook.partition(pool.betType, officialResult, winnersAdjusted)
  dividends = {}
  for each w in winnersAdjusted:
    units = pool.entries[w].units
    dividends[w] = roundDown(partitions[w] / units, pool.roundingPolicy)
  return dividends
```

---

## Appendix B) Sample Entities (JSON)

```json
{
  "poolId": "TRIO:HK-2025-10-18-R5",
  "betType": "TRIO",
  "grossStake": 1285034.50,
  "commissionRate": 0.25,
  "taxRate": 0.00,
  "entries": {
    "[1,4,7]": { "units": 233.5 },
    "[2,4,7]": { "units": 118.0 }
  },
  "roundingPolicy": "FLOOR_TO_DOLLAR",
  "brackets": { "10": [10, 28] }
}
```

---

*This design intentionally centers the domain core so rule changes require only rule module updates, not rewrites of channels or infrastructure.*
