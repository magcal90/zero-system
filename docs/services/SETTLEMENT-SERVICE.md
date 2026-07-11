# SETTLEMENT-SERVICE.md

> Zero Project · Resulting & Settlement · Clean/Hexagonal · DDD · Kafka · CQRS

## 1) Purpose & Scope
The **Settlement Service** applies official **race results** and **dividends** to bets, marks bets **SETTLED**/**VOID**/**REFUNDED**, and triggers **wallet credits** (online) or **payout instructions** (retail). For MVP, **Resulting (dividend calculation)** and **Settlement** reside in this service (design decision §85).

## 2) Architecture
- **Hexagonal**: domain (ResultingEngine, SettlementEngine), application (DeclareDividends, SettlePool, Rectify), adapters (Kafka, persistence, read APIs).
- **Aggregates**: `Dividend`, `RaceResult`, `SettlementBatch`, `BetSettlement`.
- **CQRS**: write via events; read projections for Event Info.
- **Determinism**: dividend calculators are **versioned**; exact formula + parameters stored with each declaration.

## 3) Inputs
- Active catalog inputs:
  - `bet-registered` (`com.zero.events.bet.v1.BetRegistered`) via `zero.pool.evt.v1`
  - `pool-snapshot` (`com.zero.events.pool.v1.PoolSnapshot`) via `zero.pool.evt.v1`
  - `dividend-declared` (`com.zero.events.dividend.v1.DividendDeclared`) via `zero.dividend.evt.v1`
- Optional commingling adjustments (future).

## 4) Outputs
- Active catalog outputs:
  - `dividend-declared` (`com.zero.events.dividend.v1.DividendDeclared`) via `zero.dividend.evt.v1`
  - `settlement-completed` (`com.zero.events.settlement.v1.SettlementCompleted`) via `zero.settlement.evt.v1`
  - `wallet-credit-requested` (`com.zero.events.wallet.v1.WalletCreditRequested`) via `zero.wallet.cmd.v1`
- Additional domain events in this document are design intents and are not active unless added to `event-catalog.yaml`.

## 5) Resulting (Dividend Calculation)
- Inputs: **Net Pool**, **stakes distribution**, **official result**, **commission**, **carry-over**, **jurisdiction rules**.
- Handles **dead heats**, **non-runners**, **insufficient finishers**, **void pools**.
- Produces **Dividend** records with:
  - `poolId`, `product`, `ruleVersion`
  - `winningSelections` (masks)
  - `dividendPerUnit` (Money) rounded down to the nearest whole dollar per `docs/contracts/dividends/ROUNDING-POLICY.md`
  - `declaredAt`, `basis` (snapshots hashes/ids)

`DividendDeclared` payload excerpt:
```json
{
  "poolId":"pool-789",
  "product":"WIN",
  "winningMask":"0x0000000000000010",
  "dividendPerUnit": 1234,
  "currency":"SGD",
  "ruleVersion":"win-1.0.0",
  "declaredAt":"2025-10-31T10:02:00Z"
}
```

## 6) Settlement Engine
- Consumes `DividendDeclared` → fetches all **accepted bets** from Wagering projection / Bet Pool mapping.
- For each bet:
  - **WIN**: `mask == winningMask` → payout = `unitPrice * dividendPerUnit`, rounded down to the nearest whole dollar if needed.
  - **PLACE**: `(mask & placeMask) != 0` → payout as per rule version, rounded down to the nearest whole dollar if needed.
  - **Exotics**: evaluate combinations per product rules (BANKER/DOUBLE_BANKER/SYSTEM accounted during expansion).
- For online accounts: emit `WalletCreditRequested` (batched for efficiency) on `zero.wallet.cmd.v1`.
- Canonical settlement-side async contracts now include `bet-settled`, `settlement-completed`, `bet-adjustment-computed`, and `leg-settled` as governed JSON event contracts.

## 7) Rectification & Re-Settlement
- RECT-002 mode: `COMPENSATING_DELTA_OPTION_B` (bounded foundation activation).
- Corrected result contracts are active; this slice implements recognition and explicit gated/no-op behavior for downstream compensation paths not yet implemented.
- Channel policy:
  - Retail/cash payout is bettor-final (no negative recovery against bettor).
  - Remote/account-wallet payout follows rectification delta policy and wallet recovery rules for negative deltas.
- Maintain **immutable audit trail**; never delete events—use versioned corrections.
- RECT-003 foundation: `BetAdjustmentComputed` emission is active for wallet/account-channel rectifiable bets when delta != 0.
- DATA-002: rectifiability is persisted/propagated via explicit `payoutChannel` and `bettorFinality` fields (legacy `accountId` fallback is transitional only).
- Wallet receivable lifecycle execution remains for later slices.

## 8) Persistence
- `dividend` (poolId, product, ruleVersion, winningMasksJson, dividendPerUnit, currency, declaredAt, basisSnapshotId)
- `settlement_batch` (batchId, poolId, startedAt, completedAt, basisDividendId, status, supersedesBatchId)
- `bet_settlement` (betId, poolId, outcome, payout, currency, settledAt, batchId, reason)
- `wallet_credit_outbox` (ticketId/accountId, amount, status) or unified **Outbox**
- **Projections** for Event Info: `dividend_view`, `race_result_view`, `settlement_view`

## 9) Topics & Contracts

### Consumed
- `zero.pool.evt.v1` (`BetRegistered`, `PoolSnapshot`)
- `zero.dividend.evt.v1` (`DividendDeclared`)

### Produced
- `zero.dividend.evt.v1` (`DividendDeclared`)
- `zero.settlement.evt.v1` (`SettlementCompleted`)
- `zero.wallet.cmd.v1` (`WalletCreditRequested`)
- Any additional produced events must first be registered in `docs/contracts/events/event-catalog.yaml`.

## 10) Read APIs (internal)
- `GET /api/v1/settlements/pools/{poolId}`
- `GET /api/v1/settlements/{settlementId}`
- Canonical REST surface is `docs/specs/openapi/settlement-service.openapi.yaml`.

Public-facing read access is served by Event Info Service aggregating these projections.

## 11) Configuration
```yaml
settlement:
  rounding: WHOLE_DOLLAR_DOWN
  batchSize: 5000
  wallet:
    creditTopic: zero.wallet.cmd.v1
  outbox:
    maxAttempts: 10
  rectification:
    enabled: true
```

## 12) Security
- mTLS, Kafka ACLs; JWT scopes for rectification/declare endpoints.
- Redact PII in events (ticketId hashed if exposed publicly via Event Info).

## 13) Observability
- Metrics: time-to-dividend, time-to-settle per pool, payout totals, rectification counts, DLQ.
- Tracing: end-to-end from RaceResult → Dividend → WalletCredit.
- Logging: include poolId, batchId, ruleVersion in context.

## 14) Testing Strategy
- **Unit**: dividend calculators per product & dead-heat rules; mask evaluation; rounding; refunds.
- **Contract**: JSON Kafka contracts listed in `docs/contracts/events/event-catalog.yaml`.
- **Integration**: full pipeline with Wagering+Pool sims; rectification flows.
- **Performance**: batch settlement under load; credit batching efficacy.

## 15) Failure & Compensation
- On wallet credit failure: retry/backoff via Outbox; after max attempts, alert + manual runbook.
- On inconsistent inputs (pool totals vs result): pause settlement, request operator review.
- On DLQ: capture envelope snapshot + reason; provide replay tooling.

## 16) Open Questions
- Split Resulting into a separate service when commingling/scale demands (§85).
- Confirm favourite-ranking source and tie-breaker for multi-leg substitution products.
- Exact **place rules** variants (2-place, 3-place based on starters).

**References**: ADRs §72, §80, §85; SYSTEM-DESIGN.md; WAGERING-SERVICE.md; POOL-SERVICE.md.
