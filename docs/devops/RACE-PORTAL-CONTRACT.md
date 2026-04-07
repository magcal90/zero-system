# Race Portal Contract

## Endpoint

- `GET /internal/race-portal/{raceId}`
- Internal read-only aggregation endpoint in `orchestrator-api`.

## Purpose

Provide a single portal payload for:
- race result context
- approximate dividends (`WIN`, `PLA`, `FCT`, `PFT`)
- top-3 invested selections for (`TCE`, `TRO`, `QTT`)

## Data Ownership

- Race/result context: `event-info-service`
- Approximate pool figures and inferred top-invested selections: `pool-service` reconciliation view
- Dividend-service remains source of settlement outcomes; this endpoint is an operational aggregate view.

## Important Note

Top invested selections are **approximated** using inverse estimated dividends from pool reconciliation data. They are not authoritative turnover ranking records.

## Response (shape)

```json
{
  "generatedAt": "2026-04-08T01:00:00Z",
  "raceId": "uuid-or-race-key",
  "raceResult": {
    "raceId": "uuid-or-race-key",
    "meetingId": "meeting-id",
    "raceNumber": 3,
    "phase": "RESULTED",
    "result": "1-2-3",
    "raw": {}
  },
  "approximateDividends": {
    "win": "2.10",
    "pla": "1.30",
    "fct": "9.90",
    "pft": "18.50"
  },
  "topInvestedSelections": {
    "TCE": [{ "poolType": "TCE", "selectionKey": "1", "estimatedDividend": "12.00" }],
    "TRO": [{ "poolType": "TRO", "selectionKey": "2", "estimatedDividend": "10.00" }],
    "QTT": [{ "poolType": "QTT", "selectionKey": "3", "estimatedDividend": "8.00" }]
  },
  "sourceStatus": {
    "eventInfo": { "available": true, "httpStatus": 200, "error": null },
    "pool": { "available": true, "httpStatus": 200, "error": null },
    "note": "Top invested selections are approximated by inverse estimated dividends from pool reconciliation."
  }
}
```
