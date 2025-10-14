# settlement-events.md

_All events carry `eventId`, `eventTime` (UTC), `correlationId`, `causationId`, and `schemaVersion`._

## DividendDeclared (pool-level)
```json
{
  "eventType": "DividendDeclared",
  "schemaVersion": "1.0",
  "eventId": "uuid",
  "eventTime": "2025-03-29T09:15:00Z",
  "correlationId": "raceId",
  "causationId": "RaceResultPublished.eventId",
  "poolId": "uuid",
  "raceId": "uuid",
  "rulesVersion": "HKJC-1.0",
  "declaredDividends": [
    {
      "maskFirst": "0x0008",
      "maskSecond": "0x0004",
      "maskThird": "0x0002",
      "maskFourth": "0x0001",
      "dividend": {"currency":"SGD","amount":"120.00"}
    }
  ],
  "rounding": "TRUNCATE_TO_DOLLAR"
}
```

## BetSettled (bet-level)
```json
{
  "eventType": "BetSettled",
  "schemaVersion": "1.0",
  "eventId": "uuid",
  "eventTime": "2025-03-29T09:16:10Z",
  "correlationId": "ticketId",
  "causationId": "DividendDeclared.eventId",
  "betId": "uuid",
  "ticketId": "uuid",
  "poolId": "uuid",
  "accountId": "uuid?",
  "stake": {"currency":"SGD","amount":"20.00"},
  "combinationsCount": 6,
  "result": "WIN|LOSE|REFUND",
  "payout": {"currency":"SGD","amount":"120.00"},
  "rulesVersion": "HKJC-1.0"
}
```

## TicketSettled (ticket-level)
```json
{
  "eventType": "TicketSettled",
  "schemaVersion": "1.0",
  "eventId": "uuid",
  "eventTime": "2025-03-29T09:16:30Z",
  "ticketId": "uuid",
  "accountId": "uuid?",
  "totalPayout": {"currency":"SGD","amount":"240.00"},
  "settledBets": 5,
  "channel":"ONLINE|RETAIL"
}
```

## PayoutPosted (wallet credit)
```json
{
"eventType": "PayoutPosted",
"schemaVersion": "1.0",
"eventId": "uuid",
"eventTime": "2025-03-29T09:17:00Z",
"walletId": "uuid",
"ticketId": "uuid",
"amount": {"currency":"SGD","amount":"240.00"},
"transactionId": "uuid"
}
```
