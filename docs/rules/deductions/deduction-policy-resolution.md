# Deduction Policy Resolution (Commission / Tax / Levy)

This document defines how Zero resolves the applicable deduction policy for a pool at the time the pool is **closed**.

## Why this exists
Deductions are NOT fixed per bet type:
- configurable per meeting
- configurable per product
- may be subject to promotional overrides

Therefore deduction logic must be:
- deterministic (same inputs => same applied rule)
- auditable (we can prove which rule was applied)
- version-pinned (historical pools must not change if configs change later)

## Definitions
- DeductionSchedule: a versioned set of deduction rules scoped by product and optionally by meeting.
- DeductionOverride: a time-windowed rule override that takes precedence over schedules.
- AppliedDeductionRef (pinned at pool close):
  - scheduleId
  - scheduleVersion
  - overrideId (optional)

## Resolution inputs
At pool close time, resolve using:
- meetingId
- productId
- betType (or poolType)
- poolCloseTime (operator time; use the same “race clock” convention across services)

## Precedence order (highest first)
1) Active Override matching (meetingId, productId, betType) AND poolCloseTime within override window.
2) Meeting-specific Active Schedule matching (meetingId, productId) AND effective at poolCloseTime.
3) Product-default Active Schedule matching (productId) AND effective at poolCloseTime.
4) Global default Active Schedule (no meetingId, no productId) AND effective at poolCloseTime.

If nothing matches, pool close must fail with CONFIG_NOT_FOUND.

## Effective-time semantics
Applicable iff:
effectiveFrom <= poolCloseTime < effectiveTo (or effectiveTo absent)

Overlapping effective windows for the same scope are a configuration error.

## Deduction application semantics
Each rule line defines:
- commissionRate
- taxRate (optional)
- levyRate (optional)
- applyOrder:
  - TAKEOUT_INCLUSIVE (single takeout rate; tax/levy embedded)
  - COMMISSION_THEN_TAX
  - TAX_THEN_COMMISSION
- optional rounding for deduction amounts (default: keep high precision)

### Recommended calculation
Use BigDecimal with high scale (>= 8) for intermediate values.
Do not round gross or net pools prematurely.

TAKEOUT_INCLUSIVE:
netPool = grossPool * (1 - takeoutRate)

COMMISSION_THEN_TAX:
commission = grossPool * commissionRate
taxBase    = grossPool - commission
tax        = taxBase * taxRate
netPool    = grossPool - commission - tax

TAX_THEN_COMMISSION:
tax            = grossPool * taxRate
commissionBase = grossPool - tax
commission     = commissionBase * commissionRate
netPool        = grossPool - tax - commission

## Output: what must be pinned at pool close
Pool Service must persist and publish:
- grossPool
- deductionBreakdown (commissionAmount, taxAmount, levyAmount, other)
- netPool
- appliedDeductionRef (scheduleId, scheduleVersion, overrideId?)

Settlement Service consumes netPool from PoolClosed as an economic fact and must not recompute deductions.

## Validation rules (Config Service / Admin UI)
- No overlapping effective windows for same scope.
- Schedule should cover all bet types offered for that product (or explicitly document exclusions).
- Rates in [0, 1).
- applyOrder must be present.
- Currency must match pool currency.

## Audit requirements
- Immutable history of schedule versions and overrides.
- Pool close record stores the applied reference.
- Reporting must answer:
  - which schedule version applied to Pool X?
  - was a promo override in effect?
  - how much was deducted and why?

## Cross-service contract
- Pool Service = economic authority for net pool computation
- Settlement Service = dividend authority (given net pool + results)