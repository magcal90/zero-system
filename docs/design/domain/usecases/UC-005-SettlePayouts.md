# UC-005 Settle Payouts

This use case describes how the **Settlement Service** performs the final payout operations after all pools for a race are settled. It coordinates the completion of wallet credits for online bettors and manages retail ticket payouts to close the race wagering cycle.

---

## Primary Actors
- **Settlement Service** – Coordinates final payout and publishes completion events.
- **Wallet Service** – Processes online bettor credits and refund transactions.
- **Event Service** – Updates race state to `SETTLED` when all payouts are confirmed.
- **Event Info Service** – Displays final dividends, payout summaries, and audit statuses.
- **Retail Cashier / Terminal** – Facilitates manual cash payouts for retail tickets.

---

## Pre-Conditions
1. Race status is `RESULTED` and all pools have declared dividends.
2. All bet-level settlements are computed and pending payout confirmation.
3. Wallet Service and retail terminals are online and ready for transaction processing.

---

## Main Flow
1. **Trigger Payout Settlement**  
   Settlement Service triggers the payout phase after verifying that all pool settlements are complete.

2. **Issue Wallet Credit Requests**  
   For all online bets with `WIN` outcome, publish `wallet.credit.requested` events.

3. **Retail Ticket Validation**  
   Retail terminals scan ticket IDs and validate payout eligibility via Settlement Service APIs.

4. **Wallet Credit Completion**  
   Wallet Service processes each credit and responds with `wallet.credit.completed` events, which are consumed by Settlement Service for tracking.

5. **Race-Level Completion Check**  
   Once all wallet credits and retail payouts are confirmed, Settlement Service marks race as `SETTLED`.

6. **Publish Settlement Completed Event**  
   Settlement Service publishes `settlement.completed` summarizing total payouts, refunds, commission deductions, and carry-forwards.

7. **Event Info Update**  
   Event Info Service updates all displays to show final dividends and race closed as fully settled.

---

## Alternative / Exception Flows
- **Wallet Credit Failure** – Settlement Service retries credit events or routes them to a compensation queue.
- **Retail Ticket Discrepancy** – Mismatched ticket data triggers manual reconciliation process.
- **Duplicate Credit** – Idempotency key prevents re-crediting.

---

## Post-Conditions
1. Race status is `SETTLED` in Event Service and Settlement Service.
2. All wallets and retail tickets are paid out.
3. Settlement summary logged for reconciliation and audit.
4. Race available for archival.

---

## References
- [`settlement.yaml`](../../../schemas/events/settlement.yaml)
- [`wallet.yaml`](../../../schemas/accounts/wallet.yaml)
- [`EVENT-SCHEMA.md`](../../../architecture/event-schema.md)
- [`UC-004-SettleBets.md`](./UC-004-ComputeDividends.md)
- [`UC-WorkflowOverview.md`](../../events/flows/uc_workflow_overview.md)
- [`settle-payouts-sequence.puml`](../../diagrams/services/settle-payouts-sequence.puml)
