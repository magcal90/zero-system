# UC-005-SettlePayouts – Reject Flow Wiring

## Context
Although the Settlement → Wallet payout path is implemented, the **upstream rejection chain** between Pool and Wagering is not yet producing or consuming events.  
As a result, rejected bets remain unresolved in the Wagering domain and never propagate back to the customer-facing side.

This document defines the missing wiring required to close the loop for bet rejection and refund flows.

---

## Flow Overview
1. **Customer places a bet** via Sale Terminal.
2. **Wagering Service** validates and publishes `BetPlaced` to Pool.
3. **Pool Service** validates race/pool status:
   - If valid → emits `BetAccepted`.
   - If invalid (e.g., race closed, pool full) → emits `BetRejected`.
4. **Wagering Service** consumes `BetRejected`, marks the bet as rejected, and initiates refund:
   - Publishes `WalletRefundRequested`.
5. **Wallet Service** processes the refund and publishes `WalletRefundCompleted`.
6. **Wagering Service** updates the ticket and publishes `TicketUpdated`.
7. **Notification Service** relays the refund info to Sale Terminal or Account APIs.

---

## Kafka Topics

| Topic | Producer | Consumer | Purpose |
|-------|-----------|-----------|----------|
| `BetPlaced` | Wagering | Pool | Request validation / acceptance |
| `BetRejected` | Pool | Wagering | Inform rejection reason |
| `WalletRefundRequested` | Wagering | Wallet | Trigger refund credit |
| `WalletRefundCompleted` | Wallet | Wagering | Confirm refund |
| `TicketUpdated` | Wagering | Notification | Notify frontend of final ticket state |

---

## Example Payloads

### `BetRejected`
```json
{
  "eventType": "BetRejected",
  "betId": "B123456",
  "poolId": "P001",
  "raceId": "R001",
  "reason": "Race closed before acceptance",
  "timestamp": "2025-10-19T12:34:56Z"
}
```

### `WalletRefundRequested`
```json
{
  "eventType": "WalletRefundRequested",
  "walletId": "W998877",
  "betId": "B123456",
  "amount": 10.00,
  "currency": "USD",
  "reason": "BetRejected",
  "timestamp": "2025-10-19T12:35:01Z"
}
```

### `TicketUpdated`
```json
{
  "eventType": "TicketUpdated",
  "ticketId": "T20251019001",
  "betId": "B123456",
  "status": "REJECTED",
  "refundAmount": 10.00,
  "timestamp": "2025-10-19T12:35:05Z"
}
```

---

## Integration Test Objective
Once Pool and Wagering publish/consume these events:

- ✅ PlaceBet → triggers `BetPlaced`.
- ✅ Pool rejects bet → emits `BetRejected`.
- ✅ Wagering → sends `WalletRefundRequested`.
- ✅ Wallet → processes refund.
- ✅ Ticket status → updated and notified.

This end-to-end rejection flow confirms **full lifecycle closure** even for failed bets.

---

## Future Extensions
- **Race void / abandonment:** handled via `Settlement → Wagering → Wallet` (void refunds).
- **Roll bets:** Workflow Orchestrator will listen for `LegRejected` and coordinate multi-leg refunds.
- **Audit:** Each event persisted via Outbox for idempotency and regulatory traceability.

---
