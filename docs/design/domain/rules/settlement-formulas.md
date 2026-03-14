# Settlement Formulas

This document defines the **canonical settlement formulas** for the Zero Project betting system.  
It ensures deterministic, auditable, and reproducible payout calculations across all bet types.

---

## 1. Dividend Formula

The general formula for computing dividends:

- Dividend = (Pool – Commission – Refunds) / Total Winning Units

Where:
- **Pool** = total stake collected for a bet type.
- **Commission** = house deduction (configurable per jurisdiction).
- **Refunds** = stakes returned for scratched horses or void bets.
- **Total Winning Units** = total number of winning units for that bet type.

All dividends are **expressed per base unit stake** (e.g., per $1).

### 1.1 Breakage

`Breakage` is the residual amount left in the already-net pool after the declared dividend is rounded and multiplied back across all winning units.

- **Commission** and other deductions are removed first to produce the **net pool**.
- **Breakage** is calculated afterwards from the payout declaration step.

Pool-level formula:

- `Breakage = Net Pool - Declared Payout Total`

Where:
- **Declared Payout Total** = rounded dividend per unit × total winning units
- **Breakage** is not commission; it is a separate operator-retained amount created by the declared dividend precision

Example:
- Net Pool = `820.00`
- Winning Units = `19`
- Raw Dividend = `820 / 19 = 43.1578947368...`
- Declared dividend = `43` per unit after rounding down to the nearest whole dollar
- Declared Payout Total = `43 × 19 = 817`
- Breakage = `820 - 817 = 3`

The important rule is that breakage is evaluated at the **pool total** level. It should not be described as “rounding the fractional tail of one unit” in isolation.

---

## 2. Dead Heat Handling

### 2.1 Two-Way Dead Heat
- Stake on tied selections is divided by 2.
- Each half is treated as a winning unit at full dividend.

### 2.2 Three-Way Dead Heat
- Stake is divided by 3.
- Each third is treated as a winning unit at full dividend.

### 2.3 Example
- $6 Win bet on Horse #3.
- Horse #3 ties with two others (3-way dead heat).
- Stake reduced: $6 ÷ 3 = $2 effective winning stake.
- Dividend applied on $2, remainder refunded.

---

## 3. Refund Rules

- **Scratched Horse**:  
  Stake fully refunded.

- **Non-Runners in Exotic Bets**:
    - Stake recalculated based on reduced combinations.
    - If a bet becomes invalid (e.g., all selections scratched), full refund.

- **Insufficient Starters**:
    - Win requires at least 2 starters.
    - Place requires at least 4 starters.
    - Pools voided if conditions not met → stakes refunded.

---

## 4. Jackpot Carry-Forwards

- **Tierce, Trio, Quartet, Quadro, Triple Trio** — when no winning combinations are backed, retain the net pool and carry it forward to the next pool of the same bet type (meeting- or zone-level carry as instructed by operations).
- **Forecast** — if the 1st/2nd combination is unbacked, pay the pool to the published fallback combinations (1st with 3rd, then 2nd with 3rd). If no fallback selection is backed, void and refund.
- **Place Forecast** — redistribute the pool across remaining backed combinations; void only when none are backed.
- **Roll** — no carry forward; once a leg loses the sequence stops. Refund cascades are handled leg-by-leg.

## 5. Rounding Rules

- All dividends are **rounded down to the nearest whole dollar**.
- Payouts are then computed as:  
- Payout = Dividend × Stake Units
- Any remainder left in the net pool after declared payouts is **breakage**.
- Payout amounts also follow whole-dollar truncation where needed.

- Refunds are exact (no rounding).

---

## 6. Worked Examples

### 5.1 Win Pool Example
- Pool = $100,000
- Commission = 15% = $15,000
- Refunds = $0
- Net Pool = $85,000
- Total Winning Units = 2,000

Dividend:
- Raw Dividend = `85,000 / 2,000 = 42.50`
- Declared Dividend = `$42` per `$1`

`$5` bet returns: `$42 × 5 = $210`

---

### 5.2 Place Pool Example
- Pool = $60,000
- Commission = $9,000 (15%)
- Net Pool = $51,000
- Three horses placed (1st, 2nd, 3rd).
- Total Winning Units:
    - Horse A: 1,200
    - Horse B: 800
    - Horse C: 1,000

Per-horse dividend:
- Horse A raw = `51,000 / 3 / 1,200 = 14.166...` -> declared `$14`
- Horse B raw = `51,000 / 3 / 800 = 21.25` -> declared `$21`
- Horse C raw = `51,000 / 3 / 1,000 = 17.00` -> declared `$17`

---

### 5.3 Dead Heat Example
- Pool = $40,000
- Commission = $6,000 (15%)
- Net Pool = $34,000
- Two horses dead heat for Win.
- Total Winning Units = 1,500

Effective Winning Units = 1,500 × 2 = 3,000

Dividend:
- Raw Dividend = `34,000 / 3,000 = 11.33...`
- Declared Dividend = `$11`

---

### 5.4 Exotic Bet (Trio)
- Pool = $20,000
- Commission = $3,000 (15%)
- Net Pool = $17,000
- Winning Combination Units = 400

Dividend:
- Raw Dividend = `17,000 / 400 = 42.50`
- Declared Dividend = `$42` per `$1`

---

## 7. Versioning of Settlement Rules

- Settlement formulas are **snapshotted** at settlement time.
- Each bet settlement record stores:
    - Applied formula version
    - Commission rate
    - Rounding policy
- This ensures re-settlement produces identical results, even if rules evolve later.

---

## 8. References
- `BET-RULES.md` — high-level bet types and validations.
- `rounding-rules.md` — rounding strategy details.
- ADR-003 — Settlement Formula Standardization.
