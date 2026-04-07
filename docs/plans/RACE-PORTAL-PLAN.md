# Race Portal Plan

## Scope
Read-only internal portal for race result and approximate payout/investment visibility.

## Delivered Slice

| Slice | Status | Scope |
| --- | --- | --- |
| RACE-PORTAL-001 | completed | Added `/internal/race-portal/{raceId}` endpoint and `/internal/race-portal/index.html` UI. Aggregates event-info + pool reconciliation and exposes approximate dividends and top-3 invested selections (inferred). |

## Notes
- Uses existing status-portal auth filter (extended to include `/internal/race-portal*`).
- Approximate dividends exposed for `WIN`, `PLA`, `FCT`, `PFT`.
- Top-3 invested selections exposed for `TCE`, `TRO`, `QTT`.
- Top-invested values are inferred by inverse estimated dividend from pool reconciliation data.
- Dividend service remains authoritative for settlement outcomes.

## Verification Commands

```bash
mvn -q -pl orchestrator-service/orchestrator-api -am -DskipTests compile
./scripts/check_race_portal_smoke.sh
```
