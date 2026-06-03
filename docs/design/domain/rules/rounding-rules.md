# ROUNDING-RULES

This document defines the rounding standards for dividends and payouts.

---

## 1. General Principle

- All dividends and payouts must be **rounded down to the nearest dollar**.
- No overpayment is permitted.
- Applies to both dividend declarations and customer payouts.

---

## 2. Rules

1. **Dividend Declaration**
    - Dividends are declared per unit stake.
    - Calculated dividend is truncated (rounded down) to the nearest whole dollar.

   Example: $12.37 → declared as $12.00.

2. **Payout to Bettor**
    - Bettor’s payout = declared dividend × stake units.
    - Also truncated to the nearest dollar.

   Example: Stake $10 × dividend $12.37 → payout $120.00.

3. **Refunds**
    - Refunds are exact, no rounding applied.

4. **Carry Forward**
    - If no winners, the entire pool (after commission) is carried forward, no rounding applied.

5. **Minimum Dividend Floor (Configurable)**
    - After rounding-down, a configured minimum dividend may apply to winning dividends.
    - Default MVP 2.0 runtime floor is `$1.00`.
    - Applicability is pool-type scoped in Settlement resulting and mirrored as a settlement guardrail.

---

## 3. Compliance Notes

- Default rule: **truncate down to nearest dollar**.
- Configurable if regulatory authority mandates another rounding policy.
- Minimum dividend floor is configurable and can be disabled by runtime config.
