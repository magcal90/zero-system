# SETTLEMENT-AGGREGATES.md

## Purpose
Define the Settlement domain write model, states, and transitions used to compute dividends and settle bets safely and deterministically.

## Aggregates
### PoolSettlement
- `poolId` (UUID)
- `raceId` (UUID)
- `status`: `LOCKED | RESULTED | DIVIDENDS_DECLARED | SETTLING | SETTLED | REVISED`
- `rulesVersion`
- `netPoolAmount` (after commission/tax)
- `declaredDividends`: map<poolSelectionMask, money>
- `declaredAt`

### BetSettlement
- `betId` (UUID)
- `poolId` (UUID)
- `status`: `PENDING | WIN | LOSE | REFUND | PAID | ADJUSTED`
- `stake` (money)
- `combinationsCount`
- `calculatedPayout` (money)
- `settledAt`

### TicketSettlement
- `ticketId`
- `accountId?` (online) / `channel=RETAIL|ONLINE`
- `aggregatePayout`
- `status`: `PENDING | PARTIALLY_SETTLED | SETTLED | PAID`

## State Transitions (Pool)
1. `LOCKED` → (Result received) → `RESULTED`
2. `RESULTED` → (Dividends computed) → `DIVIDENDS_DECLARED`
3. `DIVIDENDS_DECLARED` → (Apply to bets) → `SETTLING`
4. `SETTLING` → (All bets processed) → `SETTLED`
5. Any state → (official revision) → `REVISED` → recompute

## Events (high level)
- `RaceResultPublished`
- `DividendsComputed`
- `DividendDeclared`
- `BetSettled`
- `TicketSettled`
- `PayoutPosted`

## Determinism
- Every calculation references `rulesVersion` + immutable inputs (result masks, pool totals, commission schedule).
- All outputs are **rounded down** to the nearest dollar (MVP). Refunds are exact.

## Idempotency
- Settlement handlers persist `idempotencyKey = <eventId, aggregateId>`.
- Consumers record processed offsets per topic/partition for replay safety.

## Rectifications / Revisions
- Emit new `rulesVersion` per revision. Use `DividendDeclared@v2`, `BetSettled@v2` etc.
- Projections store version and surface latest, keeping history for audit.
