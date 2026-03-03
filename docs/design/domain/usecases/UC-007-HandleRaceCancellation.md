# UC-007 Handle Race Cancellation

This use case describes how the system manages the cancellation or abandonment of a race, ensuring that all active pools and bets are voided, refunds are processed, and downstream systems are updated accordingly.

---

## Primary Actors
- **Race Operator** – Initiates race cancellation or confirms automatic cancellation triggered by data feed.
- **Event Service** – Updates race state to `CANCELLED` and publishes `event.race.cancelled`.
- **Bet Pool Service** – Consumes cancellation event and transitions all active pools to `VOID`.
- **Wagering Service** – Marks all accepted bets as `VOID` and publishes refund requests.
- **Wallet Service** – Processes refund transactions for online bettors.
- **Event Info Service** – Updates race and pool displays to indicate cancellation.

---

## Pre-Conditions
1. Race is in `SCHEDULED`, `OPEN`, or `CLOSED` state.
2. Race results not yet declared.
3. Operator or system feed triggers cancellation.
4. Event Service Outbox publisher active for reliable event delivery.

---

## Main Flow
1. **Trigger Cancellation**  
   Operator issues a cancellation or system imports `RaceCancelled` feed event.

2. **Update Race Status**  
   Event Service updates race status to `CANCELLED`, records reason code, and persists timestamp.

3. **Publish RaceCancelled Event**  
   Event Service emits `event.race.cancelled` containing raceId, meetingId, and reason.

4. **Downstream Reaction – Bet Pool Service**  
   Bet Pool Service consumes the event and marks all pools for the race as `VOID`, emitting `pool.voided` per pool.

5. **Downstream Reaction – Wagering Service**  
   Wagering Service updates related bets to `REFUND_PENDING` and emits `wallet.refund.requested` events.

6. **Downstream Reaction – Wallet Service**  
   Wallet Service processes refunds and publishes `wallet.refund.completed` for audit.

7. **Downstream Reaction – Event Info Service**  
   Updates displays to show `CANCELLED` and removes race from active listings.

8. **Audit Logging**  
   Each service logs immutable records of cancellation for regulatory review.

---

## Alternative / Exception Flows
- **Partial Pool Cancellation** – Selected pools may be voided while others remain valid.
- **Refund Failure** – Wallet Service retries via Outbox; unresolved cases queued for manual reconciliation.
- **Duplicate Events** – Replayed `event.race.cancelled` ignored through idempotent handling.

---

## Post-Conditions
1. Race marked `CANCELLED` across all dependent systems.
2. Pools transitioned to `VOID`.
3. Bettors refunded through Wallet or Retail payout.
4. Event Info reflects cancellation and audit record finalized.

---

## References
- [`race.yaml`](../../../schemas/events/race.yaml)
- [`pool.yaml`](../../../schemas/events/pool.yaml)
- [`EVENT-SCHEMA.md`](../../../architecture/event-schema.md)
- [`RACE-LIFECYCLE.md`](../race_lifecycle.md)
- [`POOL-LIFECYCLE.md`](./pool_lifecycle.md)
- [`UC-WorkflowOverview.md`](../../events/flows/uc_workflow_overview.md)
- [`handle-race-cancellation-sequence.puml`](../../diagrams/services/handle-race-cancellation-sequence.puml)
