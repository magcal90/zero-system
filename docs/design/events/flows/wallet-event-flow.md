# Wallet Service – Event Flow


## 1. Overview
Handles debit/credit operations and maintains immutable transaction ledger.


## 2. High-Level Event Chain
| Stage | Event | Source | Consumer | Purpose |
|--------|--------|----------|-----------|----------|
| 1 | `WalletDebitRequested` | Wagering | Wallet | Request fund hold |
| 2 | `WalletDebitCompleted` | Wallet | Wagering | Confirm debit |
| 3 | `WalletCreditRequested` | Settlement | Wallet | Request payout |
| 4 | `WalletCreditCompleted` | Wallet | Event Info | Acknowledge credit |
| 5 | `TransactionCreated` | Wallet | Accounting / BI | Ledger sync |


## 3. Kafka Topics
- `wallet.debit.requested`
- `wallet.debit.completed`
- `wallet.credit.requested`
- `wallet.credit.completed`
- `transaction.created`


## 4. Retention
- Keep transaction logs indefinitely; publish roll-up metrics.