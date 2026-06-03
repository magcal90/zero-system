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
| RACE-PORTAL-005 | completed | Added authoritative dividend read endpoint `GET /api/v1/dividends/races/{raceId}` and originally wired race portal official dividend source default to dividend-service. |
| RACE-PORTAL-006 | completed | Added race deep-link UX support in portal UI (`?raceId=` auto-load, URL state update, copy-link action). |
| RACE-PORTAL-007 | completed | Added docker/runtime smoke script (`check_race_portal_runtime_smoke.sh`) and strict readiness-gate phase with artifact capture (`/tmp/race-portal-runtime-smoke.json`). |
| RACE-PORTAL-008 | completed | Added low-cardinality race portal source metrics (`zero.race.portal.source.fetch.total`, `zero.race.portal.source.fetch.latency`) tagged by `source` and `outcome` only. |
| RACE-PORTAL-009 | completed | Added orchestrator internal OpenAPI parity guard script and wired it into Module Verification orchestrator job. |
| RACE-PORTAL-010 | completed | Added operator UX improvements: auto-refresh controls, source last-success timestamps, and explicit official/approx badges. |
| RACE-PORTAL-011 | completed | Added meeting lookup endpoint (`/internal/race-portal/lookup`) to resolve and return race snapshots from `meetingId + raceNumber`. |
| RACE-PORTAL-012 | completed | Added meeting comparison endpoint (`/internal/race-portal/compare`) and UI table for recent race official-vs-approx dividend deltas. |
| RACE-PORTAL-013 | completed | Added diagnostics links/paths in race portal payload and UI panel for status portal/readiness/runtime evidence visibility. |
| RACE-PORTAL-014 | completed | Added observability rule/query/dashboard coverage for race portal source degradation signal. |
| RACE-PORTAL-015 | completed | Added contract test guard for dividend API payload evolution and backward-compatible required-field expectations. |
| RACE-PORTAL-016 | completed | Added short-TTL in-memory cache for race snapshot and meeting comparison endpoints to reduce repetitive upstream load. |
| RACE-PORTAL-017 | completed | Added pagination/sort controls (`limit`, `offset`, `sort`) on meeting comparison endpoint and UI usage. |
| RACE-PORTAL-018 | completed | Added endpoint-level race portal metrics (`zero.race.portal.endpoint.requests.total`, `zero.race.portal.endpoint.latency`). |
| RACE-PORTAL-019 | completed | Extended runtime smoke to assert lookup and compare paths in addition to raceId snapshot endpoint. |
| RACE-PORTAL-020 | completed | Hardened deep-link/share behavior (whitelisted params + input sanitization) and added explicit secure-operator guidance. |
| RACE-PORTAL-021 | completed | Added strict request validation and explicit `400` behavior for race/meeting lookup and compare query inputs. |
| RACE-PORTAL-022 | completed | Added comparison controls in UI (`limit`, `offset`, `sort`) for operator-driven meeting window inspection. |
| RACE-PORTAL-023 | completed | Extended deep-link state with compare params (`compareLimit`, `compareOffset`, `compareSort`) for reproducible sharing. |
| RACE-PORTAL-024 | completed | Updated internal OpenAPI/contract docs with race-portal parameter constraints and `400` response behavior. |
| RACE-PORTAL-025 | completed | Added focused controller tests for invalid input handling and compare parameter passthrough. |
| RACE-PORTAL-026 | completed | Extended runtime smoke to assert invalid compare query handling (`sort=bad`) returns `400` as contractually expected. |
| RACE-PORTAL-027 | completed | Added `zero.race.portal.cache.entries` gauge for snapshot and meeting-comparison cache entry visibility. |
| RACE-PORTAL-028 | completed | Added `zero.race.portal.compare.rows` metric to track comparison row-count distributions over time. |
| RACE-PORTAL-029 | completed | Documented runtime-smoke invalid-input coverage and race-portal metric additions in ops/dev runbooks. |
| RACE-PORTAL-030 | completed | Consolidated race-portal hardening notes to keep next-slice handoff explicit and low-risk. |
| RACE-PORTAL-031 | completed | Added `totalRaces` to compare payload so operators can see full meeting race cardinality before pagination. |
| RACE-PORTAL-032 | completed | Updated UI compare status line to show `shown` vs `total` race counts for better operator context. |
| RACE-PORTAL-033 | completed | Extended runtime compare smoke assertions to validate `totalRaces` payload consistency. |
| RACE-PORTAL-034 | completed | Updated race portal contract docs with compare response metadata semantics. |
| RACE-PORTAL-035 | completed | Added plan notes to lock comparison payload metadata as part of race-portal baseline. |
| RACE-PORTAL-036 | completed | Added optional `refresh=true` cache-bypass support to snapshot/lookup/compare endpoints for operator troubleshooting. |
| RACE-PORTAL-037 | completed | Added race-portal UI cache-bypass toggle and deep-link state propagation for reproducible investigations. |
| RACE-PORTAL-038 | completed | Added cache-bypass metric tracking via `zero.race.portal.cache.bypass.total`. |
| RACE-PORTAL-039 | completed | Updated OpenAPI/contract/runbook docs with cache-bypass parameter semantics. |
| RACE-PORTAL-040 | completed | Updated controller test stubs/signatures to keep race-portal regression signal aligned with new refresh path. |
| RACE-PORTAL-041 | completed (env-blocked rerun) | Attempted strict runtime readiness gate for real-stack proof; local Docker daemon unavailable in this session, rerun required in Docker-ready env. |
| RACE-PORTAL-042 | completed | Expanded Grafana ops portal with race-portal cache entries, cache-bypass ratio, and compare-row p95 panels. |
| RACE-PORTAL-043 | completed | Added `ZeroRacePortalCacheBypassHigh` alert to detect prolonged excessive cache-bypass behavior. |
| RACE-PORTAL-044 | completed | Updated observability query pack and docs for new race-portal cache/bypass/compare-row operational signals. |
| RACE-PORTAL-045 | completed | Added explicit next-step rerun guidance for strict runtime-readiness and merge-go criteria after environment recovery. |
| RACE-PORTAL-046 | completed | Hardened runtime smoke with orchestrator health pre-check and explicit skipped-artifact output when unavailable in non-strict contexts. |
| RACE-PORTAL-047 | completed | Enforced strict-mode orchestrator requirement for race-portal runtime smoke in readiness execution and runtime-readiness CI workflow. |
| RACE-PORTAL-048 | completed | Added strict readiness summary guardrail: strict runs fail when any phase artifact reports `SKIPPED` unless explicitly allowlisted. |
| RACE-PORTAL-049 | completed | Updated CI/runbook documentation for strict skip policy and operational override mechanism. |
| RACE-PORTAL-050 | completed | Re-ran strict readiness gate after strict-skip enforcement and confirmed end-to-end PASS with no strict skip violations. |
| RACE-PORTAL-051 | completed | Added regression guard script and fixture-based test script for strict skip policy behavior (`fail` on unallowlisted skip, `pass` on allowlisted/non-strict). |
| RACE-PORTAL-052 | completed | Extended runtime-readiness GitHub step summary to surface strict skip allowlist and violation count/details for faster diagnosis. |
| RACE-PORTAL-053 | completed | Added race-portal strict-skip merge-go closeout guidance and explicit verification checklist for future reruns. |
| RACE-PORTAL-054 | completed | Recorded strict readiness evidence from GitHub Actions (`runtime-readiness-report`, run `24199079986`) and closed the race-portal stabilization train. |

## Notes
- Uses existing status-portal auth filter (extended to include `/internal/race-portal*`).
- Approximate dividends exposed for `WIN`, `PLA`, `FCT`, `PFT`.
- Official dividends exposed when optional URL template is configured.
- Top-3 invested selections exposed for `TCE`, `TRO`, `QTT`.
- Top-invested values are inferred by inverse estimated dividend from pool reconciliation data.
- Settlement service remains authoritative for settlement outcomes and official dividend reads.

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
- Race portal official source default originally pointed to dividend-service
  endpoint; Settlement modularization later moved the default to Settlement.

## RACE-PORTAL-005A Notes
- During Settlement resulting modularization, the same read endpoint contract was
  added under `settlement-service`.
- Race portal official source defaults now point to Settlement:
  `http://settlement-service:8080/api/v1/dividends/races/{raceId}`.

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

## RACE-PORTAL-016 Notes
- Added `race.portal.cache-ttl` and `race.portal.cache-max-entries` configuration.
- Implemented bounded in-memory cache for:
  - `snapshot(raceId)`
  - `compareMeeting(meetingId, limit, offset, sort)`

## RACE-PORTAL-017 Notes
- Compare endpoint now supports:
  - `limit` (bounded 1..50)
  - `offset` (>=0)
  - `sort` (`raceNumber_desc` default, `raceNumber_asc`)
- UI compare calls now include full parameter set.

## RACE-PORTAL-018 Notes
- Added endpoint metrics in controller:
  - `zero.race.portal.endpoint.requests.total`
  - `zero.race.portal.endpoint.latency`
- Tags use low-cardinality dimensions: `endpoint`, `outcome`.

## RACE-PORTAL-019 Notes
- Runtime smoke now validates:
  - `/internal/race-portal/{raceId}`
  - `/internal/race-portal/lookup`
  - `/internal/race-portal/compare`
- Reuses INT-001 evidence files when present (`/tmp/int001-race.json`).

## RACE-PORTAL-020 Notes
- Deep-link construction now starts from clean path and only includes whitelisted params.
- Added client-side sanitization for `raceId`, `meetingId`, `raceNumber`.
- Updated contract/runbook with explicit internal/auth guidance.

## RACE-PORTAL-021 Notes
- Controller now validates:
  - token fields (`raceId`, `meetingId`) against `^[A-Za-z0-9._:-]{1,120}$`
  - `raceNumber` within `1..999`
  - compare `limit` (`1..50`), `offset` (`>=0`), `sort` (`raceNumber_desc|raceNumber_asc`)
- Invalid requests return `400` and are tracked with endpoint metric outcome `invalid`.

## RACE-PORTAL-022 Notes
- Added UI inputs for compare `limit`, `offset`, and `sort`.
- Compare calls now use operator-selected values instead of fixed defaults.

## RACE-PORTAL-023 Notes
- Added compare query params to deep-link copy and browser URL state updates.
- Portal init now restores compare controls from query parameters.

## RACE-PORTAL-024 Notes
- OpenAPI now declares race-portal parameter constraints and explicit `400` responses.
- Contract/runbook docs now include race-portal input validation rules.

## RACE-PORTAL-025 Notes
- Controller tests now cover:
  - compare `offset`/`sort` passthrough
  - invalid lookup input returning `400`
  - invalid compare input returning `400`

## RACE-PORTAL-026 Notes
- Runtime smoke now checks invalid compare sort (`sort=bad`) and expects `400`.
- This keeps runtime behavior aligned with controller validation/OpenAPI contract.

## RACE-PORTAL-027 Notes
- Added `zero.race.portal.cache.entries{entity=snapshot|meeting_comparison}` gauge.
- Provides direct operational visibility into short-TTL cache occupancy.

## RACE-PORTAL-028 Notes
- Added `zero.race.portal.compare.rows` distribution metric.
- Enables trend monitoring for comparison payload fanout under real usage patterns.

## RACE-PORTAL-029 Notes
- Updated runbook/contract references to include:
  - invalid-input runtime-smoke expectation
  - race-portal cache and compare-row metrics.

## RACE-PORTAL-030 Notes
- Race-portal hardening now includes:
  - input validation (`400` on invalid)
  - deep-link hygiene
  - endpoint/source/cache/row metrics
  - runtime smoke for positive and negative path checks.

## RACE-PORTAL-031 Notes
- Compare payload now includes `totalRaces` (meeting races available before pagination).

## RACE-PORTAL-032 Notes
- UI compare status now renders `shown=<rows.length>, total=<totalRaces>`.

## RACE-PORTAL-033 Notes
- Runtime smoke now asserts compare payload includes numeric `totalRaces`.
- Smoke also validates `totalRaces >= rows.length`.

## RACE-PORTAL-034 Notes
- Contract docs now describe compare metadata (`totalRaces` + paginated rows).

## RACE-PORTAL-035 Notes
- Comparison metadata behavior captured in plan baseline for next-slice compatibility.

## RACE-PORTAL-036 Notes
- Added `refresh` query parameter to:
  - `GET /internal/race-portal/{raceId}`
  - `GET /internal/race-portal/lookup`
  - `GET /internal/race-portal/compare`
- `refresh=true` bypasses cache read but still writes latest computed result back into cache.

## RACE-PORTAL-037 Notes
- UI now includes `Bypass cache` toggle.
- Toggle is propagated in fetch calls and deep-link URL state.

## RACE-PORTAL-038 Notes
- Added cache bypass metric:
  - `zero.race.portal.cache.bypass.total{entity=snapshot|meeting_comparison}`

## RACE-PORTAL-039 Notes
- OpenAPI + contract + runbook now declare optional `refresh` behavior.

## RACE-PORTAL-040 Notes
- Updated controller tests and service stub overrides for new refresh-aware method signatures.

## RACE-PORTAL-041 Notes
- Ran `./scripts/run_mvp2_readiness_gate.sh --strict`.
- Result: blocked by local environment (`Cannot connect to the Docker daemon at unix:///var/run/docker.sock`).
- Action: rerun strict gate in Docker-ready environment before merge closeout.

## RACE-PORTAL-042 Notes
- Updated `LOG-008` Grafana dashboard with:
  - `Race Portal Cache Entries`
  - `Race Portal Cache Bypass Ratio (5m)`
  - `Race Portal Compare Rows p95 (5m)`

## RACE-PORTAL-043 Notes
- Added alert:
  - `ZeroRacePortalCacheBypassHigh`
- Trigger: cache-bypass ratio above `30%` for `10m`.

## RACE-PORTAL-044 Notes
- Expanded PromQL query pack with race-portal cache and compare-row queries.
- Updated observability README scope and portal panel description.

## RACE-PORTAL-045 Notes
- Merge-go requirement for this slice train:
  1. Restore Docker daemon availability.
  2. Re-run `./scripts/run_mvp2_readiness_gate.sh --strict`.
  3. Confirm strict report status `PASS` and race-portal runtime phase pass.

## RACE-PORTAL-046 Notes
- `check_race_portal_runtime_smoke.sh` now probes orchestrator health first.
- When orchestrator is unavailable and strict requirement is not enabled, the script emits:
  - artifact `/tmp/race-portal-runtime-smoke.json`
  - payload status `SKIPPED` with reason `orchestrator-unreachable`.

## RACE-PORTAL-047 Notes
- `run_mvp2_readiness_gate.sh` enforces race-portal orchestrator requirement in strict mode by default.
- `runtime-readiness-report.yml` sets `RACE_PORTAL_RUNTIME_REQUIRE_ORCHESTRATOR=true` for strict dispatch runs.

## RACE-PORTAL-048 Notes
- Readiness summary generation now detects phase artifacts containing `{"status":"SKIPPED"}`.
- In strict mode, any non-allowlisted skipped phase causes final summary `status=FAIL`.
- Escape hatch (explicit, temporary): `MVP2_STRICT_SKIP_ALLOWLIST="<phase1>,<phase2>"`.

## RACE-PORTAL-049 Notes
- Updated CI runbook with strict-mode skip policy and allowlist override guidance.

## RACE-PORTAL-050 Notes
- Strict readiness rerun (Docker-ready environment) completed with:
  - `status=PASS`
  - `strictSkipViolations=[]`

## RACE-PORTAL-051 Notes
- Added scripts:
  - `scripts/check_mvp2_strict_skip_guard.sh`
  - `scripts/test_mvp2_strict_skip_guard.sh`
- Regression checks lock behavior:
  - strict + skip violation => fail
  - strict + allowlisted/no violation => pass
  - non-strict => pass

## RACE-PORTAL-052 Notes
- Runtime-readiness workflow summary now reports:
  - `strictSkipAllowlist`
  - `strictSkipViolations` count
  - violating phase names when present

## RACE-PORTAL-053 Notes
- Merge-go checklist for strict policy hardening:
  1. `./scripts/test_mvp2_strict_skip_guard.sh` passes.
  2. strict readiness summary includes no skip violations.
  3. runtime-readiness workflow summary exposes allowlist/violations fields.

## RACE-PORTAL-054 Notes
- External proof recorded:
  - workflow: `runtime-readiness-report`
  - mode: `strict`
  - run id: `24199079986`
  - outcome: `PASS`
- Race-portal runtime/readiness stabilization train (`RACE-PORTAL-041..054`) is now considered closed.
- Follow-up work should move to non-race-portal runtime hardening or feature roadmap slices.

## RACE-PORTAL-011 Notes
- Added internal endpoint:
  - `GET /internal/race-portal/lookup?meetingId=...&raceNumber=...`
- Returns `404` when no race matches meeting+number.

## RACE-PORTAL-012 Notes
- Added internal endpoint:
  - `GET /internal/race-portal/compare?meetingId=...&limit=...`
- Compares official vs approximate dividends across recent races for meeting.

## RACE-PORTAL-013 Notes
- Added diagnostics block to race portal payload with:
  - status portal URL
  - readiness summary file path + presence flag
  - race portal runtime-smoke artifact path + presence flag

## RACE-PORTAL-014 Notes
- Added PromQL query and alert for race portal source degradation.
- Added Grafana panel: `Race Portal Source Degradation (5m)`.

## RACE-PORTAL-015 Notes
- Added contract test coverage for dividend API shape and required fields:
  - endpoint presence
  - response required keys
  - declaration required/optional key constraints

## Deferred Notes
- Follow-up candidate: persist race-portal cache via distributed cache only if multi-instance consistency becomes operationally necessary.

## Verification Commands

```bash
mvn -q -pl orchestrator-service/orchestrator-api -am -DskipTests compile
./scripts/check_race_portal_smoke.sh
./scripts/check_orchestrator_internal_openapi_parity.sh
```
