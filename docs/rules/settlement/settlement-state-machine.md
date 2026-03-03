# Settlement State Machine (Versioned)

Per (raceId, poolId):

OPEN -> CLOSED (PoolClosed received)
CLOSED -> RESULTED (RaceResultPublished v1 received)
RESULTED -> DIVIDEND_DECLARED (DividendDeclared v1)
DIVIDEND_DECLARED -> SUPERSEDED (RaceResultCorrected v2 received)
SUPERSEDED -> DIVIDEND_DECLARED (DividendDeclared v2)
DIVIDEND_DECLARED -> ADJUSTED (BetAdjustmentComputed emitted for impacted bets)

Notes:
- Multiple corrections allowed (v3, v4...)
- Settlement must be idempotent per version