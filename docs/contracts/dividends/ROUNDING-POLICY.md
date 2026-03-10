# Dividend And Payout Rounding Policy

Status: active canonical policy for current implementation.

This file defines the active rounding policy used by dividend and settlement calculations.
It supersedes conflicting legacy wording that stated floor/truncate to whole dollars.

## Canonical Rule

1. Internal calculation precision must remain high precision decimal (scale >= 8) until rounding points.
2. Dividend per unit must be rounded to the nearest `0.10` using `HALF_UP`.
3. Bet payout and refund monetary amounts must be rounded to currency minor units (`0.01` for SGD/HKD) using `HALF_UP`.
4. Dead-heat and other pool allocation transforms must be applied before dividend rounding.
5. No whole-dollar truncation rule is active for the current implementation.

## Governance Notes

- `docs/adr/ADR-003-Settlement-Formula-Standardization.md` is currently `Proposed`; its content is not automatically active until accepted.
- If a new accepted ADR changes rounding policy, this file and affected service/rules docs must be updated in the same change.
