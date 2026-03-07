# Rectification & Dividend Versioning (Recalculation on Correction)

Zero supports dividend recalculation when an official correction occurs
(e.g., result order change, late non-starter ruling, dead-heat revision).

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
2) Settlement consumes official result version `1` from the active result contract (when cataloged) → compute dividends v1.
3) If correction arrives:
    - Settlement consumes official corrected result version `2` from the active correction contract (when cataloged)
    - Settlement recomputes dividends v2
    - Settlement computes per-bet deltas (v2 - v1) and issues adjustment events.

Note: Result publication/correction integration contracts are planned unless present in `docs/contracts/events/event-catalog.yaml`.

## Adjustment semantics
For each settled bet:
delta = payout(v_new) - payout(v_old)

- If delta > 0: additional payout (credit wallet / payout due)
- If delta < 0: recovery required
    - Policy option: allow negative wallet (debt), or create receivable, or block
    - Must be explicit: "RecoveryPolicy"

## Idempotency keys
- DividendDeclared: (raceId, poolId, dividendVersion)
- BetAdjustmentComputed: (betId, poolId, fromDividendVersion, toDividendVersion)

Consumers must de-duplicate by these keys.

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
