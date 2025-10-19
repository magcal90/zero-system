# Ledger Semantics (Simple)

Model: single-entry transactions with running balance.

Types: DEBIT, REFUND, PAYOUT, ADJUSTMENT
Idempotency: `referenceId` scoped per type; duplicates ignored.
Currency Guard: reject debits where request currency mismatches stored wallet currency.
OccurredAt: ledger captures the authoritative timestamp for each transaction and propagates it via `wallet.debited` payloads and envelope metadata.
Persistence: materialized in `wallets` and `wallet_transactions` tables via the `JpaWalletLedger` adapter.
Outbox: publish Wallet events after durable write.
