# Dividend And Payout Rounding Policy

Status: active canonical policy for current implementation.

This file defines the active rounding policy used by dividend and settlement calculations.
It supersedes older draft wording that described nearest `0.10` rounding.

## Canonical Rule

1. Internal calculation precision must remain high precision decimal (scale >= 8) until rounding points.
2. Dividend per unit must be rounded down to the nearest whole dollar.
3. Bet payout amounts must also be rounded down to the nearest whole dollar because they are derived from whole-dollar declared dividends.
4. Dead-heat and other pool allocation transforms must be applied before dividend rounding.
5. Minimum dividend policy (MVP 2.0):
   - if enabled, and a winning dividend is positive but below configured floor after rounding-down, the declared dividend is floored to the configured minimum.
   - default runtime floor is `1.00` with per-pool-type applicability configured by `DIVIDEND_MINIMUM_POOL_TYPES`.
   - settlement applies the same minimum floor as a guardrail via `SETTLEMENT_MINIMUM_DIVIDEND_*` when consuming declared dividends.
6. Refunds remain exact unless a product-specific rule states otherwise.
7. No nearest `0.10` policy is active for the current implementation.
8. `Breakage` must be treated as a distinct pool-level value:
   - `Breakage = Net Pool - Declared Payout Total`
   - it is separate from commission/deductions
   - it is assessed after dividend declaration, not by describing the fractional tail of a single winning unit in isolation

## Governance Notes

- `docs/adr/ADR-003-Settlement-Formula-Standardization.md` is currently `Proposed`; its content is not automatically active until accepted.
- If a new accepted ADR changes rounding policy, this file and affected service/rules docs must be updated in the same change.
