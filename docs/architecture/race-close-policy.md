# race-close-policy.md

## Objective
Avoid wallet-debit/refund surges and ensure integrity at jump time.

## Time Sources
- **Authoritative clock:** Operator Clock Service (UTC).
- Race stores both `localStartTime` (venue) and `operatorStartTime` (UTC-adjusted).

## Policy
1. **Early Cutoff:** Wagering stops accepting new bets once `RaceClosingSoon` arrives (e.g., T-10s).
2. **Hard Close:** On `RaceClosed` (at T-0), Wagering flushes in-flight queues; remaining unregistered bets are rejected.
3. **Ordering:** Pool Service locks pool on `RaceClosed`; post-lock registrations are deterministically rejected.
4. **Compensation:** If Wallet was debited but Pool rejected, Wagering emits `WalletRefundRequested` with original idempotency ref.
5. **Idempotency:** All PlaceBet ops carry `idempotencyKey`; refunds reuse the same reference family.
6. **Skew Handling:** Nodes use NTP; enforce `±100ms` skew window; late bets beyond skew rejected locally.
7. **Monitoring:** Dashboards for: in-flight bet queue, refund rate, consumer lag, outbox backlog.

## Events
- `RaceClosingSoon` → internal back-pressure/admission control.
- `RaceClosed` → external, authoritative close.