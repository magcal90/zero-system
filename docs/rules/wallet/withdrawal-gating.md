# Withdrawal Gating with Receivables

## Rule
If wallet has active receivables total > 0:
- withdrawals are blocked
- outbound transfers optionally blocked (MVP: block withdrawals only)

## API/Command behavior
- Withdraw request:
    - if blocked -> reject with error: WITHDRAWAL_BLOCKED_RECEIVABLE
    - include totalReceivableAmount in error response

## Unblock condition
When active receivables total == 0:
- withdrawals unblocked automatically

## Projection
Wallet has derived field:
- withdrawalStatus: ALLOWED | BLOCKED
- blockedReason: RECEIVABLE