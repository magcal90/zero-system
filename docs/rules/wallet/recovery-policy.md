# Recovery Policy for Negative Adjustments (Rectification)

When dividends are recalculated, some bets may have been overpaid previously.
For delta < 0 on remote/account-wallet payouts, Zero must recover funds in a controlled and auditable way.
Retail/cash payouts are final for bettor-facing funds and are out of scope for wallet recovery execution.

## Decision (MVP): Option B — Receivable + Withdrawal Block
If a customer is overpaid due to rectification:
1) Create a Receivable ledger item for the negative delta amount.
2) Do NOT auto-debit cash immediately.
3) Block withdrawals (and optionally limit transfers) until the receivable is settled.
4) Future credits (e.g., winnings, top-ups) can be automatically applied to reduce the receivable
   according to AllocationPolicy.

Rationale:
- Avoids surprise auto-debits that can cause disputes.
- Keeps the wallet ledger immutable and auditable.
- Provides a deterministic recovery mechanism compatible with event-driven settlement adjustments.

## Definitions
- Receivable: an amount owed by the account to the operator due to overpayment.
- AllocationPolicy: rules for how incoming credits are applied when a receivable exists.

## AllocationPolicy (MVP)
Apply incoming wallet credits in this order:
1) Reduce active receivables (oldest first)
2) Remaining amount increases available balance

## What is blocked
- Withdrawals are blocked when active receivable total > 0.
- Optional: block outbound transfers while receivable exists.

## Events involved
- BetAdjustmentComputed (Settlement -> Wallet)
- ReceivableCreated (Wallet)
- ReceivableReduced (Wallet)
- ReceivableSettled (Wallet)
- WithdrawalBlocked / WithdrawalUnblocked (Wallet projection or status change)

Activation note:
- Rectification contracts are active under `COMPENSATING_DELTA_OPTION_B`.
- Recovery execution applies to wallet/account channel only.

## Audit Requirements
- Every receivable must reference the originating adjustment:
  (betId, poolId, fromDividendVersion, toDividendVersion)
- Receivable state is append-only (created/reduced/settled), never edited in place.
