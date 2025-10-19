# Race State Machine

This document defines the lifecycle states of a race.

---

## States
1. **SCHEDULED** – Race created and scheduled in Event Service.
2. **OPEN** – Pool is open for betting. Bets can be accepted.
3. **CLOSED** – Race has jumped. No more bets allowed.
4. **RESULTED** – Official results have been entered.
5. **SETTLED** – All bets have been processed and settled.

---

## Transitions
- `SCHEDULED → OPEN` (RaceOpened event)
- `OPEN → CLOSED` (RaceClosed event)
- `CLOSED → RESULTED` (RaceResultEntered)
- `RESULTED → SETTLED` (Settlement complete)

---

## Events
- **RaceOpened** – Pools open, bets can be placed.
- **RaceClosed** – Bets rejected after this point.
- **RaceResultPublished** – Official placings published.
- **RaceSettled** – Settlement Service completes bet processing.
