# Race Portal Plan

## Scope
Read-only internal portal for race result and approximate payout/investment visibility.

## Delivered Slice

| Slice | Status | Scope |
| --- | --- | --- |
| RACE-PORTAL-001 | completed | Added `/internal/race-portal/{raceId}` endpoint and `/internal/race-portal/index.html` UI. Aggregates event-info + pool reconciliation and exposes approximate dividends and top-3 invested selections (inferred). |
| RACE-PORTAL-002 | completed | Added source-status transparency in API/UI so event-info/pool/dividend source health and errors are visible directly in the portal page. |
| RACE-PORTAL-003 | completed | Added optional official-dividend source integration (`race.portal.dividend-official-url-template`) with resilient fallback (`not-configured`) to avoid hard runtime coupling. |
| RACE-PORTAL-004 | completed | Updated contract and focused tests to lock payload shape for official/approx dividend dual-view and source-status behavior. |
| RACE-PORTAL-005 | pending | Bind to authoritative dividend-service read endpoint when one is available in-repo and lock schema contract. |
| RACE-PORTAL-006 | completed | Added race deep-link UX support in portal UI (`?raceId=` auto-load, URL state update, copy-link action). |
| RACE-PORTAL-007 | pending | Add race-portal runtime smoke in strict readiness path (docker-backed) with artifact capture. |
| RACE-PORTAL-008 | completed | Added low-cardinality race portal source metrics (`zero.race.portal.source.fetch.total`, `zero.race.portal.source.fetch.latency`) tagged by `source` and `outcome` only. |

## Notes
- Uses existing status-portal auth filter (extended to include `/internal/race-portal*`).
- Approximate dividends exposed for `WIN`, `PLA`, `FCT`, `PFT`.
- Official dividends exposed when optional URL template is configured.
- Top-3 invested selections exposed for `TCE`, `TRO`, `QTT`.
- Top-invested values are inferred by inverse estimated dividend from pool reconciliation data.
- Dividend service remains authoritative for settlement outcomes.

## RACE-PORTAL-002 Notes
- Added `sourceStatus.dividend` in payload and rendered source rows in UI for all upstream dependencies.
- Explicitly shows `httpStatus` and error text to speed runtime triage.

## RACE-PORTAL-003 Notes
- Added `race.portal.dividend-official-url-template` property (blank by default).
- Endpoint remains non-blocking when official source is absent; returns `error=not-configured`.
- Parser accepts common shapes (`dividendsByType`, `dividends`, or `declarations/items` arrays).

## RACE-PORTAL-004 Notes
- Contract doc updated to include `officialDividends` and `sourceStatus.dividend`.
- Controller smoke test now asserts official dividends and `not-configured` fallback path.

## Deferred Notes
- `RACE-PORTAL-005` remains deferred because no authoritative dividend REST read endpoint is currently defined in `dividend-service` codebase; current wiring is intentionally optional.
- `RACE-PORTAL-007` is intentionally deferred to avoid coupling lightweight module-verification with heavy runtime-compose proof.

## Verification Commands

```bash
mvn -q -pl orchestrator-service/orchestrator-api -am -DskipTests compile
./scripts/check_race_portal_smoke.sh
```
