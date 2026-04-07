# OBS Portal Plan

## Scope
Incremental rollout for a Zero System operations portal without destabilizing MVP runtime flows.

## Slice Status

| Slice | Status | Scope |
| --- | --- | --- |
| OBS-PORTAL-001 | completed | Grafana ops dashboard asset + links panel, wired into observability pack/export checks. |
| OBS-PORTAL-002 | completed | Added read-only `/internal/status-portal` endpoint in orchestrator-api aggregating configured actuator health URLs + readiness gate summary file. |
| OBS-PORTAL-003 | completed | Added static frontend page (`/internal/status-portal/index.html`) + lightweight Basic auth gate for `/internal/status-portal*` + runbook/query-pack links. |
| OBS-PORTAL-004 | completed | Added alert badge data (Alertmanager API, optional) + incident history from readiness summary files to portal payload and UI. |

## OBS-PORTAL-001 Notes
- Added Grafana dashboard file: `ops/observability/grafana/log-008-mvp2-ops-portal-dashboard.json`.
- Included dashboard export in `scripts/run_demo_observability_stack.sh`.
- Extended `scripts/validate_observability_pack.py` to validate dashboard presence and basic schema.
- Updated `ops/observability/README.md` usage with dashboard import guidance.

## Verification Commands

```bash
python3 scripts/validate_observability_pack.py
./scripts/check_observability_query_pack_consistency.sh
mvn -q -pl orchestrator-service/orchestrator-api -am test -DskipITs
```

## Deferred to OBS-PORTAL-002+
- No new runtime service in slice 001.
- No auth/session model in slice 001.
- No live alertmanager integration in slice 001.

## OBS-PORTAL-002 Notes
- Added endpoint: `GET /internal/status-portal` in `orchestrator-api`.
- Endpoint response includes:
  - service health snapshots from configured actuator URLs
  - readiness gate snapshot from file path (`status.portal.gate-summary-path`)
  - computed `overallStatus` (`UP` / `DEGRADED` / `DOWN`)
- Default targets are configured in `orchestrator-api` application.yml and remain env-overridable.
- This slice stays read-only and does not create a new service or frontend.

## OBS-PORTAL-003 Notes
- Added static page: `/internal/status-portal/index.html` that polls `/internal/status-portal` every 15s.
- Added lightweight auth filter for `/internal/status-portal*` requiring HTTP Basic when enabled.
- Added config:
  - `status.portal.auth.enabled`
  - `status.portal.auth.username`
  - `status.portal.auth.password`
- Added runbook/query-pack links in the portal page.

## OBS-PORTAL-004 Notes
- Extended status payload with:
  - `alerts` (enabled/available/firingCount/totalCount/error)
  - `incidents[]` (recent readiness summary snapshots)
- Added optional config:
  - `status.portal.alert-manager-enabled`
  - `status.portal.alert-manager-api-url`
  - `status.portal.incident-history-dir`
  - `status.portal.incident-history-glob`
  - `status.portal.incident-history-limit`
- Updated portal frontend to display:
  - alert badge text
  - incident history list
- Kept behavior read-only and resilient when Alertmanager/history files are unavailable.
