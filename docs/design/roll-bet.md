# Roll Bet Specification (ROLL_WIN)

A facilitation bet that rolls winnings/refunds from one **WIN** pool leg to the next race's **WIN** pool.
RollBet does **not** have its own pool.

## Fields
- `rollBetId`, `accountId`
- `strategy: ROLL_WIN` (future: `ROLL_PLACE`, `ROLL_FORECAST`)
- `legs[]`: ordered (legNumber, raceId, poolId)
- `initialStake`, `currentStake`, `status`

## Flow
1) Place RollBet → debit wallet once.
2) Leg settles → if WON or REFUNDED, carry stake forward via `RollBetContinued`.
3) Final leg WON → credit `finalPayout` to wallet via `WalletPayoutCredited`.
4) Any leg LOST → terminate via `RollBetCompleted` (status=LOST).
