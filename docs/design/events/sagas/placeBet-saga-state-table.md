# Place Bet Saga State Table

| State | Event | Next State | Action |
|--------|--------|-------------|---------|
| INITIATED | BetPlaced | WALLET_DEBITTING | Debit wallet |
| WALLET_DEBITTING | WalletDebitCompleted | POOL_REGISTERING | Register bet in pool |
| POOL_REGISTERING | PoolAccepted | COMPLETED | Issue ticket |
| POOL_REGISTERING | PoolRejected | COMPENSATING | Trigger refund |
| COMPENSATING | WalletRefundCompleted | CANCELLED | End saga |

Timeout: 15 seconds for wallet and pool confirmations.
Pool confirmation timeout handling: stale `POOL_REGISTERING` / `POOL_REQUESTED` cases enter operator reconciliation first; do not trigger automatic refund unless the accept path has been ruled out.
