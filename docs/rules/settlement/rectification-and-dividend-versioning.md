# Rectification & Dividend Versioning (Recalculation on Correction)

Zero supports dividend recalculation when an official correction occurs
(e.g., result order change, late non-starter ruling, dead-heat revision).

## RECT-002 Active Scope
- `rectification-v1` contracts are active in `docs/contracts/events/event-catalog.yaml`.
- Rectification governance mode is `COMPENSATING_DELTA_OPTION_B`.
- Runtime execution in RECT-002 is bounded to corrected-event recognition with explicit gated/no-op downstream handling where full compensation lifecycle is not yet implemented.

## GOV-003 Activation Prerequisites
Rectification runtime is activation-ready only when this full contract set is present and active in catalog:
- `race-result-corrected`
- `bet-adjustment-computed`
- `receivable-created`
- `receivable-reduced`
- `receivable-settled`

Partial activation is invalid.

## Target Execution Semantics
- `COMPENSATING_DELTA_OPTION_B`
- Positive delta: additional payout.
- Negative delta: create receivable (no immediate auto-debit), per ADR-020.

## Principles
1) Dividends are versioned, not overwritten.
2) Each declared dividend references the economic inputs used:
    - PoolClosed.netPool (pinned)
    - appliedDeductionRef (pinned)
    - official ResultVersion (versioned)
    - RuleSetVersion (versioned)
3) Corrections produce a new ResultVersion which triggers a new DividendVersion.
4) Downstream systems (Wallet / Payout) must be able to apply adjustments
   deterministically and idempotently.

## Entities
- RaceResult (versioned): resultVersion = 1..n
- DividendDeclaration (versioned): dividendVersion = 1..n per (raceId, poolId)
- SettlementAdjustment: delta payout per bet / ticket based on dividend changes

## Event flow (high level)
1) Settlement consumes PoolClosed (net pool pinned).
2) Settlement consumes official result version `1` from the active result contract (when cataloged) -> compute dividends v1.
3) If correction arrives and correction contracts are active:
   - Settlement consumes official corrected result version `2` from active correction contract
   - Settlement recomputes dividends v2
   - Settlement computes per-bet deltas (v2 - v1) and issues adjustment events.

Note: Result publication/correction integration contracts are planned unless present in `docs/contracts/events/event-catalog.yaml`.

## Adjustment semantics
For each settled bet:
delta = payout(v_new) - payout(v_old)

## Channel-based rectification policy (active)
- Retail / cash payout:
  - Once a winning payout has been made in cash (or equivalent retail settlement), payout is final for bettor-facing funds.
  - No negative recovery is performed against the bettor.
  - Later corrections may update internal accounting, reporting, or operator-side records only.
- Remote / account wallet payout:
  - Wallet-based payouts are subject to rectification after corrected results/dividends.
  - If `delta > 0`: credit additional amount.
  - If `delta < 0`: apply active wallet recovery policy.
  - Re-settlement must be idempotent and version-aware.

## Idempotency keys
- DividendDeclared: (raceId, poolId, dividendVersion)
- BetAdjustmentComputed: (betId, poolId, fromDividendVersion, toDividendVersion)

Consumers must de-duplicate by these keys.

## GOV-DATA-001 Foundation
To enable deterministic RECT-003 delta computation without executing wallet recovery yet:
- `DividendDeclared` must carry `resultVersion`, `dividendVersion`, and `previousDividendVersion`.
- Settlement persistence must retain per-bet settlement basis per dividend version:
  `betId`, `poolId`, `raceId`, canonical selection identity (`selectionKey` + `selectionMask1..4`), legacy `selectionIndex` (compatibility-only),
  `stake`, `resultVersion`, `dividendVersion`, `previousDividendVersion`,
  plus settled payout/refund outcome.
- Future `BetAdjustmentComputed` emission identity remains:
  `(betId, poolId, fromDividendVersion, toDividendVersion)`.
- Runtime rectifiability basis is explicit business data:
  - `payoutChannel` (`WALLET_ACCOUNT` | `RETAIL_CASH`)
  - `bettorFinality` (`RECTIFIABLE` | `BETTOR_FINAL`)
  Transitional fallback to legacy `accountId` inference is allowed only for pre-promotion records/events.

## Audit requirements
- Never delete prior versions.
- Provide complete lineage:
  PoolClosed → ResultVersion → DividendVersion → Adjustments → Wallet transactions

## Negative delta handling
Settlement emits BetAdjustmentComputed with delta < 0.
Wallet Service:
- creates Receivable for abs(delta)
- does not perform immediate debit
- blocks withdrawals until receivable settled
- allocates future credits to receivable first
