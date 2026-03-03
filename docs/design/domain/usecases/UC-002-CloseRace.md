# UC-002 Close Race

This use case describes how a **race** is transitioned from an **OPEN** to **CLOSED** state by the **Event Service**, ensuring that no new bets are accepted and all related pools are locked. This transition propagates asynchronously to all subscribing services (Wagering, Bet Pool, Event Info, etc.) through Kafka events.

---

## Primary Actors
- **Race Operator** – Triggers race closure manually or via automated schedule (e.g. race jump time).
- **Event Service** – System of record for race and pool states; initiates closure and publishes `RaceClosed` events.
- **Wagering Service** – Stops accepting new bets once notified that a race is closed.
- **Bet Pool Service** – Locks pool entries, finalizes totals for dividend calculation.
- **Event Info Service** – Updates public race information feeds and display systems.

---

## Pre-Conditions
1. Race status is `OPEN`.
2. All dependent pools exist and are in `ACCEPTING` or `ACTIVE` state.
3. Race timing has been verified against the master clock (venue/local/standard time alignment).
4. Outbox publisher for `RaceClosed` is active to ensure guaranteed event delivery.

---

## Main Flow
1. **Trigger Race Closure**  
   Operator (manual) or system scheduler (auto) initiates closure for the race identified by `raceId`.

2. **Update Race State**  
   Event Service updates race status to `CLOSED` in its domain store, and cascades status updates to all associated pools (`LOCKED`).

3. **Publish RaceClosed Event**  
   Event Service emits `event.race.closed` with payload containing `raceId`, `meetingId`, and timestamps for audit.  
   (See `EVENT-SCHEMA.md`.)

4. **Downstream Reaction – Wagering Service**  
   Wagering Service consumes `RaceClosed` and immediately:
   - Stops accepting new bets for the race.  
   - Rejects in-flight bet requests with reason `RACE_CLOSED`.  
   - Publishes `wallet.refund.requested` events for any Sagas that failed mid-flight.

5. **Downstream Reaction – Bet Pool Service**  
   Bet Pool Service consumes `RaceClosed`, sets pool state to `LOCKED`, and freezes total bet amounts for dividend computation.

6. **Downstream Reaction – Event Info Service**  
   Event Info Service updates public race status to `CLOSED`, reflecting in retail terminals, online dashboards, and web feeds.

7. **Eventual Consistency Assurance**  
   Services replay missed events from Kafka offsets upon recovery. Periodic reconciliation ensures that all pools for the race are in `LOCKED` state before resulting.

---

## Alternative / Exception Flows
- **Late Race Closure** – If closure is delayed past jump time, Wagering may have already self-locked via local timer; duplicate `RaceClosed` events are ignored (idempotent handling).
- **Event Publish Failure** – Outbox record retained until successfully published; retried automatically.
- **Consumer Downtime** – Each downstream service resumes from its Kafka offset, ensuring at-least-once delivery.
- **Pool Inconsistency** – Reconciliation job in Pool Service validates no `ACCEPTING` pools remain for closed races.

---

## Post-Conditions
1. Race status is `CLOSED` in Event Service and all consumers’ projections.
2. All associated pools are `LOCKED` and ready for dividend computation.
3. All pending bets for the race are rejected or refunded.
4. `RaceClosed` event and downstream actions are persisted with audit timestamps.

---

## References
- [`race.yaml`](../../../schemas/events/race.yaml) – Race schema and lifecycle states.  
- [`pool.yaml`](../../../schemas/events/pool.yaml) – Pool structure and locking rules.  
- [`EVENT-SCHEMA.md`](../../../architecture/event-schema.md) – Definition of `event.race.closed` payload.  
- [`RACE-LIFECYCLE.md`](../race_lifecycle.md) – Lifecycle transitions and state machine.  
- [`UC-001-PlaceBet.md`](./UC-001-PlaceBet.md) – Related upstream use case where race/pool state validation occurs.  
- [`close-race-sequence.puml`](../../diagrams/services/close_race_sequence.puml) – Sequence diagram showing inter-service flow.