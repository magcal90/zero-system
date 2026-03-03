# UC-004 Settle Bets

This use case describes how the **Settlement Service** processes declared dividends to determine individual bet outcomes, calculate payouts, and update wallet balances or retail payout records. It represents the final stage in the race wagering lifecycle after results have been published.

---

## Primary Actors
- **Settlement Service** – Computes bet-level results and issues wallet credit or payout events.
- **Wallet Service** – Processes credit or refund transactions for online accounts.
- **Event Service** – Maintains the authoritative state of the race (`SETTLED`).
- **Event Info Service** – Updates public-facing channels with final payout information.
- **Bet Pool Service** – Provides dividend data and total pool information for settlement calculation.
- **Audit / Logging Service** – Captures settlement events for compliance and reconciliation.

---

## Pre-Conditions
1. Race status is `RESULTED`.
2. All pools have `dividend.declared` events available.
3. Bets associated with the race are stored in Wagering Service with accepted status.
4. Wallet accounts (for online channels) are active and accessible.
5. Outbox publisher and Kafka event topics are available to ensure reliable event propagation.

---

## Main Flow
1. **Start Settlement Process**  
   Triggered automatically by `dividend.declared` or `allPools.resulted` events from Settlement Service.

2. **Retrieve Bets for Race**  
   Settlement Service retrieves all accepted bets linked to the race and their corresponding pools.

3. **Determine Bet Outcomes**  
   For each bet:
   - Match selection masks against winning combinations from `dividend.declared`.
   - Determine outcome (`WIN`, `PLACE`, `REFUND`, or `LOSE`).
   - Calculate payout = `stake × dividend`, rounded down to nearest unit (per `BET-RULES.md`).

4. **Generate Settlement Records**  
   Persist settlement records for each bet, including:
   - `betId`, `poolId`, `outcome`, `payoutAmount`, and timestamps.
   - Reference to source dividend and race result version.

5. **Credit Wallets or Retail Payout**  
   - For **online accounts**, publish `wallet.credit.requested` event to Wallet Service.  
   - For **retail bets**, mark ticket as `PAYOUT_READY` for cashier processing.

6. **Update Pool and Race Status**  
   - When all bets in a pool are settled, emit `pool.settled`.
   - When all pools are settled, emit `race.settled` and update Event Service to `SETTLED`.

7. **Publish Settlement Summary**  
   - Publish `settlement.completed` for each race summarizing totals, payouts, refunds, and commission applied.
   - Event Info Service consumes and updates public payout boards.

---

## Alternative / Exception Flows
- **Dividend Missing** – Settlement is suspended until valid `dividend.declared` received.
- **Wallet Credit Failure** – Retry via outbox mechanism; unresolved items moved to exception queue.
- **Data Mismatch** – If bet selection masks mismatch published results, the bet is flagged for manual investigation.
- **Revised Results** – If a corrected result is published (`RaceResultAmended`), the service triggers a re-settlement process for affected bets.

---

## Post-Conditions
1. All bets in the race are settled and stored with final outcomes.
2. Wallets credited for winning bets and refunds completed.
3. Race and pools marked `SETTLED` in Event and Pool Services.
4. Settlement summaries available for reconciliation and reporting.
5. Immutable audit records written for regulatory compliance.

---

## References
- [`dividend.yaml`](../../../schemas/events/dividend.yaml) – Declared dividend schema.
- [`bet.yaml`](../../../schemas/bets/bet.yaml) – Bet structure for settlement processing.
- [`EVENT-SCHEMA.md`](../../../architecture/event-schema.md) – Event definitions for settlement lifecycle.
- [`BET-RULES.md`](../rules/bet-rules.md) – Defines payout rounding and refund conditions.
- [`POOL-LIFECYCLE.md`](./pool_lifecycle.md) – Pool state transitions leading to settlement.
- [`RACE-LIFECYCLE.md`](../race_lifecycle.md) – Race transition from Resulted → Settled.
- [`settle-bets-sequence.puml`](../../diagrams/services/settle_bets_sequence.puml) – Sequence diagram showing inter-service settlement flow.

