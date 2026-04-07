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
| RACE-PORTAL-005 | completed | Added authoritative dividend read endpoint `GET /api/v1/dividends/races/{raceId}` and wired race portal official dividend source default to dividend-service. |
| RACE-PORTAL-006 | completed | Added race deep-link UX support in portal UI (`?raceId=` auto-load, URL state update, copy-link action). |
| RACE-PORTAL-007 | completed | Added docker/runtime smoke script (`check_race_portal_runtime_smoke.sh`) and strict readiness-gate phase with artifact capture (`/tmp/race-portal-runtime-smoke.json`). |
| RACE-PORTAL-008 | completed | Added low-cardinality race portal source metrics (`zero.race.portal.source.fetch.total`, `zero.race.portal.source.fetch.latency`) tagged by `source` and `outcome` only. |
| RACE-PORTAL-009 | completed | Added orchestrator internal OpenAPI parity guard script and wired it into Module Verification orchestrator job. |
| RACE-PORTAL-010 | completed | Added operator UX improvements: auto-refresh controls, source last-success timestamps, and explicit official/approx badges. |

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

## RACE-PORTAL-005 Notes
- Added `dividend-service` read endpoint: `GET /api/v1/dividends/races/{raceId}`.
- Added dedicated service spec file: `docs/specs/openapi/dividend-service.openapi.yaml`.
- Race portal official source default now points to dividend-service endpoint.

## RACE-PORTAL-007 Notes
- Added runtime smoke script: `scripts/check_race_portal_runtime_smoke.sh`.
- Wired into strict readiness gate as phase: `Race Portal Runtime Smoke`.
- Captured artifact: `/tmp/race-portal-runtime-smoke.json`.

## RACE-PORTAL-009 Notes
- Added guard script: `scripts/check_orchestrator_internal_openapi_parity.sh`.
- Wired into module verification orchestrator job before portal smokes.

## RACE-PORTAL-010 Notes
- Added operator-centric UI controls: auto-refresh, interval selector, and per-source `lastSuccess`.
- Added explicit UI badges for `official` vs `derived` dividend cards.

## Deferred Notes
- Follow-up candidate: extend portal to accept `meetingId + raceNumber` lookup as convenience input (currently raceId deep-link only).

## Verification Commands

```bash
mvn -q -pl orchestrator-service/orchestrator-api -am -DskipTests compile
./scripts/check_race_portal_smoke.sh
./scripts/check_orchestrator_internal_openapi_parity.sh
```
