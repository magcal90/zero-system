# Race Portal Contract

## Endpoint

- `GET /internal/race-portal/{raceId}`
- `GET /internal/race-portal/lookup?meetingId=...&raceNumber=...`
- `GET /internal/race-portal/compare?meetingId=...&limit=...&offset=...&sort=raceNumber_desc|raceNumber_asc`
- Internal read-only aggregation endpoint in `orchestrator-api`.
- Optional `refresh=true` query flag bypasses in-memory cache for troubleshooting on snapshot/lookup/compare endpoints.

## Purpose

Provide a single portal payload for:
- race result context
- official dividends (when configured)
- approximate dividends (`WIN`, `PLA`, `FCT`, `PFT`)
- top-3 invested selections for (`TCE`, `TRO`, `QTT`)
- diagnostics links/paths to status/readiness evidence

## Data Ownership

- Race/result context: `event-info-service`
- Official dividends: `settlement-service` read endpoint (`GET /api/v1/dividends/races/{raceId}`), configurable via `race.portal.dividend-official-url-template`
- Approximate pool figures and inferred top-invested selections: `pool-service` reconciliation view
- Settlement remains source of official dividend and settlement outcomes; this endpoint is an operational aggregate view.

## Important Note

Top invested selections are **approximated** using inverse estimated dividends from pool reconciliation data. They are not authoritative turnover ranking records.

## Security Notes

- Internal-only endpoint family; keep behind trusted network boundaries.
- Keep `STATUS_PORTAL_AUTH_ENABLED=true` with non-default credentials in shared/non-local environments.
- Deep-link sharing should only include whitelisted query parameters (`raceId`, `meetingId`, `raceNumber`, `compareLimit`, `compareOffset`, `compareSort`) and no credentials/tokens.
- `refresh=true` is allowed for internal troubleshooting links and should be used sparingly to avoid unnecessary upstream load.

## Request Validation Rules

- `raceId` and `meetingId` must match `^[A-Za-z0-9._:-]{1,120}$`
- `raceNumber` must be `1..999`
- compare `limit` must be `1..50`
- compare `offset` must be `>= 0`
- compare `sort` must be `raceNumber_desc` or `raceNumber_asc`
- invalid inputs return `400`

## Operational Metrics

- Source fetch metrics:
  - `zero.race.portal.source.fetch.total`
  - `zero.race.portal.source.fetch.latency`
- Endpoint metrics:
  - `zero.race.portal.endpoint.requests.total`
  - `zero.race.portal.endpoint.latency`
- Cache and comparison metrics:
  - `zero.race.portal.cache.entries{entity=snapshot|meeting_comparison}`
  - `zero.race.portal.compare.rows`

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
  "officialDividends": {
    "win": "2.05",
    "pla": "1.20",
    "fct": "8.90",
    "pft": "17.00"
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
    "dividend": { "available": true, "httpStatus": 200, "error": null },
    "note": "Top invested selections are approximated by inverse estimated dividends from pool reconciliation. Official dividends are fetched from configured dividend source URL."
  },
  "diagnostics": {
    "statusPortalUrl": "/internal/status-portal/index.html",
    "readinessSummaryPath": "/tmp/mvp2-readiness-summary.json",
    "readinessSummaryPresent": true,
    "runtimeSmokeEvidencePath": "/tmp/race-portal-runtime-smoke.json",
    "runtimeSmokeEvidencePresent": true
  }
}
```

## Compare Response Notes

- `GET /internal/race-portal/compare` returns:
  - `totalRaces`: meeting races found before pagination
  - `rows`: paginated comparison rows after `limit/offset/sort`
