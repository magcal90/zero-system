# UC-008 Amend Race Result

This use case describes how the system manages an **amendment of official race results** after initial publication and settlement. It ensures all affected bets are reprocessed, and wallets or retail records are adjusted with a full audit trail for compliance.

---

## Primary Actors
- **Race Operator** – Confirms amended official results following a stewards’ inquiry or correction.
- **Event Service** – Updates race result data and publishes `event.race.result.amended`.
- **Settlement Service** – Reverses prior settlements and re-applies corrected payouts.
- **Wallet Service** – Executes debit and credit adjustments for affected bettors.
- **Event Info Service** – Updates displays and reports to show corrected results and dividends.
- **Audit / Logging Service** – Records amendment trail, before/after deltas, and reconciliation status.

---

## Pre-Conditions
1. Race status is `RESULTED` or `SETTLED`.
2. Amendment order or corrected results received from official authority.
3. Original result and settlement records retained in immutable audit logs.
4. Re-settlement capability enabled in Settlement Service.

---

## Main Flow
1. **Trigger Amendment**  
   Operator or result feed sends amended results with new finishing order and timestamps.

2. **Update Race Record**  
   Event Service updates race with `resultVersion = n+1` and publishes `event.race.result.amended`.

3. **Reverse Previous Settlements**  
   Settlement Service identifies affected bets and generates reversal entries:
   - `wallet.debit.requested` for overpaid bets.
   - `wallet.credit.requested` for newly winning bets.

4. **Recompute Dividends**  
   Settlement Service computes updated dividends and publishes `dividend.declared.v2`.

5. **Re-Settle Bets**  
   Settlement Service re-applies corrected payouts and emits `settlement.completed.v2` events.

6. **Wallet Adjustments**  
   Wallet Service processes debit/credit adjustments, ensuring account balances reflect corrected totals.

7. **Event Info Updates**  
   Event Info Service refreshes race display and payout boards, marking the result as *“Amended”* with a reference to version history.

8. **Audit and Compliance Logging**  
   All amendment actions, financial deltas, and timestamps recorded for regulatory verification.

---

## Alternative / Exception Flows
- **Partial Amendment** – Only specific pools affected; others remain unchanged.
- **Wallet Adjustment Failure** – Retries queued; unresolved items sent for manual correction.
- **Multiple Amendments** – Each amendment increments resultVersion and triggers new re-settlement.

---

## Post-Conditions
1. Race result updated to new version.
2. Settlement re-calculated and finalized for all affected bets.
3. Wallet and payout adjustments completed.
4. Audit trail available for every financial and data modification.
5. Event Info reflects amended results and versioned dividends.

---

## References
- [`race.yaml`](../../schemas/events/race.yaml)
- [`dividend.yaml`](../../schemas/events/dividend.yaml)
- [`EVENT-SCHEMA.md`](../../architecture/event-schema.md)
- [`UC-005-SettlePayouts.md`](../USECASES/UC-005-SettlePayouts.md)
- [`RACE-LIFECYCLE.md`](../RULES/race-lifecycle.md)
- [`POOL-LIFECYCLE.md`](../RULES/pool-lifecycle.md)
- [`amend-race-result-sequence.puml`](../DIAGRAMS/amend-race-result-sequence.puml)
