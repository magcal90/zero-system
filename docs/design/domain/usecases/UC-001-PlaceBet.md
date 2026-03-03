# UC-001 Place Bet

This use case describes how a bettor submits a **bet slip** (one request containing multiple bet entries) and receives a **ticket** summarising which bets were accepted or rejected.

---

## Primary Actors
- **Bettor** – Submits the bet slip through a retail terminal or online channel.
- **Wagering Service** – Validates each bet entry, persists the results, and issues the ticket.
- **Wallet Service** – Debits funds for accepted bets (online channels).
- **Bet Pool Service** – Updates pools for accepted bets.

---

## Pre-Conditions
1. Bettor is authenticated (online) or operating an authorised terminal (retail).
2. Pools referenced on the bet slip are open for wagering.
3. Ticket idempotency key (`requestId` / correlationId) is supplied when the channel supports retries and doubles as the correlation id propagated across downstream events.

---

## Main Flow
1. **Submit Bet Slip**  
   Bettor submits a JSON payload that conforms to `BetSlip` in [`betTicket.yaml`](../../../schemas/bets/betTicket.yaml). The slip is a stack of bet entries, each containing selections, stakes, and channel metadata.

2. **Initial Ticket Record**  
   Wagering Service creates a provisional ticket with status `PENDING`, generates `ticketId`, and records the channel, account, and submitted timestamp.

3. **Validate Bets**  
   For each bet entry on the slip:
   - Decode selection masks (`betSelection.yaml`) using the supplied `selectionFormat`.
   - Check pool state, minimum/maximum stakes, and quick-pick or banker rules (per `BET-RULES.md`).
   - If validation fails, mark the bet `REJECTED` and record `statusReason`.

4. **Reserve / Debit Funds**  
 For accepted bets, total stake is calculated (`betUnit × baseStake × combinationsCount`). Online channels request a wallet debit; retail channels simply reserve cash at the terminal.

5. **Persist Ticket Outcome**  
   Once all bets are processed:
   - Update ticket status: `ACCEPTED` (all bets), `PARTIALLY_ACCEPTED` (mix), or `REJECTED` (none accepted).
   - Store counts of accepted/rejected bets and embed the original slip for auditing.
   - Each accepted or rejected bet is persisted with a reference back to the `ticketId`.

   For roll bets (`betType = ROLL_WIN`), the roll-bet saga records additional leg metadata so subsequent legs can be reinvested automatically (see the `roll-bet-reinvestment` sequence diagram).

6. **Issue Ticket Response**  
   Return the ticket structure (`BetTicket`) to the bettor. The `ticketId`, `requestId`, and `correlationId` are echoed so they can be used for tracking across wallet, pool, and settlement logs. The ticket lists each bet with its final status, lifecycle timestamps, and the ticket-level metadata needed for settlement and auditing.

7. **Downstream Notifications**  
   Publish `bet.accepted` / `bet.rejected` events per bet to inform pool updates, wallet settlement, and logging services (see `EVENT-SCHEMA.md`).

---

## Alternative / Exception Flows
- **Wallet Debit Failure** – If the wallet debit fails after validation, mark the bet `REJECTED`, populate `statusReason`, and downgrade the ticket status accordingly.
- **Pool Closure During Processing** – Bets queued after a pool closes are rejected with reason `POOL_CLOSED`; remaining bets continue.
- **Duplicate Request** – When a slip with the same `requestId` is received, return the previously issued ticket without reprocessing the bets.

---

## Post-Conditions
1. Ticket and bet records are persisted with full audit history (`createdAt`, `acceptedAt`, `rejectedAt`, `settledAt`).
2. Accepted bets are ready for downstream pool aggregation and eventual settlement.
3. Bettor receives the ticket identifier required for cashing out winnings or querying bet history.

---

## References
- [`betTicket.yaml`](../../../schemas/bets/betTicket.yaml) – Request/response schema.
- [`bet.yaml`](../../../schemas/bets/bet.yaml), [`betSelection.yaml`](../../../schemas/bets/betSelection.yaml) – Bet and selection structures.
- [`channelCodes.yaml`](../../../schemas/bets/channelCodes.yaml) – Canonical channel enumeration.
- [`BET-RULES.md`](../rules/bet-rules.md) – Pool-specific validation rules.
- [`EVENT-SCHEMA.md`](../../../architecture/event-schema.md) – Event payloads emitted for bet lifecycle changes.
- [`roll-bet-reinvestment.puml`](../../diagrams/events/roll-bet-reinvestment.puml) – Sequence diagram illustrating reinvestment across legs.
