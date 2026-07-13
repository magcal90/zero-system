# ADR-003: Settlement Formula Standardization

## Status
Proposed

## Context
Settlement is the most sensitive part of the betting system. Regulators require **deterministic, auditable, and reproducible payout calculations**. Current rules are captured in `BET-RULES.md` and `rounding-rules.md`, but formulas are scattered.

Challenges:
- Multiple bet types (Win, Place, Trio, Quartet).
- Pool commission deductions.
- Dead heat handling.
- Rounding policies.
- Reproducibility in case of disputes or re-settlement.

## Decision
We will define a **canonical settlement formula standard** for all bet types, captured in `settlement-formulas.md`:

1. **Dividend Formula**
- Dividend = (Pool – Commission – Refunds) / Total Winning Units

2. **Dead Heat Handling**
- Dead heat stakes are proportionally reduced, dividends computed accordingly.
- Triple dead heats handled by splitting stake three ways.

3. **Refund Rules**
- Scratched runners → stakes refunded.
- Minimum starters → pool voided.

4. **Rounding**
- Round dividends down to the nearest whole dollar.

5. **Examples**
- Provide worked payout examples for each bet type.

The **settlement logic will be versioned**:
- Settlement formulas are stored as a **rule snapshot** at bet settlement time.
- This ensures re-settlement produces identical results, even if formulas evolve later.

## Consequences
- ✅ Regulatory compliance via explicit documented formulas.
- ✅ Deterministic reproducibility of settlement runs.
- ✅ Auditable by regulators using formula snapshots.
- ❌ Extra complexity in storing formula versions.
- ❌ Requires training and testing to validate against historical data.

## Implementation Note: Dividend Result Rows

Current LOCAL_CALCULATED MVP stores dividend result rows in
`settlement_declared_dividend.result_rows VARCHAR(8000)`.

This is acceptable for current MVP scenarios, but it is a temporary storage
shape. Future jackpot-supported products such as TCE, TRO, QDO, QTT, TTR, and
Double Trio, plus complex dead-heat result-row expansion, should move to a
normalized table:

`settlement_declared_dividend_result_line`

Rationale:
- avoids VARCHAR size limits
- avoids delimiter escaping concerns
- avoids compact-string parsing fragility
- supports richer reporting and audit queries

## Alternatives Considered
- **Code-only settlement logic (no doc/spec)**:
- + Faster to implement.
- - High regulatory risk, poor auditability.
- **Central regulator formula engine**:
- + Ensures compliance.
- - Removes control from system, integration-heavy.
