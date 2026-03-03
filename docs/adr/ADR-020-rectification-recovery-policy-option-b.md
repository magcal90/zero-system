# ADR-020: Rectification Recovery Policy Uses Receivables (Option B)

## Status
Accepted

## Context
Dividend recalculation on corrections can produce negative deltas for previously settled bets
(overpayments). We must recover funds without causing customer disputes and while preserving
auditability.

## Decision
Use Option B:
- Create a Receivable for negative deltas.
- Block withdrawals while receivable exists.
- Apply future credits to reduce receivables according to AllocationPolicy.

No automatic immediate cash debit is performed for negative deltas.

## Consequences
### Positive
- Transparent, auditable recovery
- Minimizes customer shock vs auto-debit
- Deterministic event-driven implementation

### Trade-offs
- Requires receivable tracking model and withdrawal gating
- Operational handling needed if receivable remains unpaid for long periods

## Notes
- Receivable must carry strong references to adjustment and dividend versions.
- Idempotency keys must prevent duplicate receivables for the same adjustment.
