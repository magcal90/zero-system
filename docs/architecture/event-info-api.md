# Event Info Service API (Live Only)

## GET /races?from=now&limit=50
Current & upcoming races, status, times, pools.

## GET /races/{raceId}
Race details incl. runners, scratches, pools, status.

## GET /pools/{poolId}
Pool totals, favouriteSelection, status.

## GET /races/{raceId}/results
Returns results & dividends if published; else 404.

Notes:
- Backed by projections from lifecycle + settlement events.
- UTC timestamps; clients localize.
