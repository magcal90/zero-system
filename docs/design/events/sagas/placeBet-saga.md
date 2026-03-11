# PlaceBet Saga (Narrative)

This document describes the Saga workflow for bet placement across Wagering, Wallet, and Bet Pool Services.

---

## Actors
- **Customer / Terminal** – places bets.
- **Wagering Service** – validates bet, calculates stake, orchestrates Saga.
- **Wallet Service** – debits or refunds funds.
- **Bet Pool Service** – accepts or rejects bet into the pool.

---

## Saga Flow
1. **Customer submits bet** via Sale Terminal or Online Wagering.
2. **Wagering Service** validates race/pool availability (via Event Service) and calculates `numCombinations` + `totalStake`.
3. **Wagering Service** publishes `BetPlacementRequested`.
4. **Wallet Service** attempts to debit stake:
    - If successful → publishes `WalletDebited`.
    - If insufficient funds → publishes `WalletDebitFailed`.
5. **Bet Pool Service** consumes `WalletDebited`, validates race/pool still open:
    - If accepted → publishes `BetAccepted`.
    - If rejected (race closed, horse scratched) → publishes `BetRejected`.
6. **Wagering Service** consumes pool response:
    - If `BetAccepted` → issues **Ticket**.
    - If `BetRejected` → publishes `WalletRefundRequested`.
    - If no pool outcome arrives and the saga stays in `POOL_REQUESTED` after wallet debit → reconcile as a replay/trace incident before refunding.
7. **Wallet Service** refunds funds → publishes `WalletRefunded`.
8. Final outcome:
    - **Accepted** → Ticket issued.
    - **Rejected** → Refund, no ticket.

---

## Key Notes
- Saga ensures no bet remains debited without being placed.
- Compensation flow handles rejections after wallet debit.
- Stale timeout cases are not auto-refunded; they require reconciliation so an accepted bet in DLQ is not refunded incorrectly.
- Prevents phantom bets or stuck wallet debits.
