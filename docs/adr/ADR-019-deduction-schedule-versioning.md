# ADR-019: Deductions Are Meeting/Product Configurable with Version Pinning

## Status
Proposed

## Context
Deductions (commission/tax/levy) are not fixed per bet type. They are configurable per meeting and product, and may be temporarily modified by promotional overrides.

Economic correctness and auditability require each closed pool to record the exact deduction rule applied.

## Decision
1) Introduce DeductionSchedule (versioned) and DeductionOverride (time-windowed).
2) Resolve applicable deductions at pool close time using precedence:
   Override > Meeting Schedule > Product Default > Global Default.
3) Pool Service computes and publishes:
    - grossPool
    - deductionBreakdown
    - netPool
    - appliedDeductionRef (scheduleId, scheduleVersion, overrideId?)
4) Settlement Service consumes PoolClosed.netPool as an economic fact and does not recompute deductions.

## Consequences
### Positive
- Deterministic, auditable deductions
- Config changes don’t rewrite history (version pinned)
- Clear separation: Pool economics vs Settlement dividends

### Trade-offs
- Requires Config/Admin capability and overlap validation
- Slightly larger event payload

## Notes
- Use BigDecimal for all computations
- Dividend/payout rounding policies are separate from deduction rounding
