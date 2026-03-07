# Settlement State Machine (Versioned)

Per (raceId, poolId):

OPEN -> CLOSED (pool closure signal received)
CLOSED -> RESULTED (official result publication event received, when active/cataloged)
RESULTED -> DIVIDEND_DECLARED (DividendDeclared v1)
DIVIDEND_DECLARED -> SUPERSEDED (official corrected result event received, when active/cataloged)
SUPERSEDED -> DIVIDEND_DECLARED (DividendDeclared v2)
DIVIDEND_DECLARED -> ADJUSTED (bet-adjustment event emitted for impacted bets, when active/cataloged)

Notes:
- This is a versioning behavior model; only events present in `docs/contracts/events/event-catalog.yaml` are active integration contracts.
- Multiple corrections allowed (v3, v4...)
- Settlement must be idempotent per version
