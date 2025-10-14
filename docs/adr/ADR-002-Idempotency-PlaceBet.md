# ADR-002: Idempotency for PlaceBet API

## Status
Accepted

## Context
Customers may retry placing bets due to:
- Network timeouts
- Frontend retries
- Duplicate API calls

Without idempotency, retries can create duplicate bets, leading to incorrect pools and payouts.

## Decision
- `PlaceBetRequest` will include an `idempotency_key` (UUID).
- The Wagering Service will:
    - Store idempotency keys in a short-lived cache (Redis).
    - Reject duplicate requests with the same key.
- Keys are scoped to **customerId + cartId**.

## Consequences
- ✅ Prevents accidental duplicate bets.
- ✅ Safe for retries in distributed workflows.
- ❌ Requires Redis storage + cleanup policy.
- ❌ Slight increase in API complexity.

## Alternatives Considered
- **No idempotency handling**:
    - + Simpler.
    - - Risk of duplicate bets and wrong payouts.
- **Client-side deduplication only**:
    - + Less backend state.
    - - Unreliable if clients misbehave.
