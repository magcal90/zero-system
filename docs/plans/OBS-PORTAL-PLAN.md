# OBS Portal Plan

## Scope
Incremental rollout for a Zero System operations portal without destabilizing MVP runtime flows.

## Slice Status

| Slice | Status | Scope |
| --- | --- | --- |
| OBS-PORTAL-001 | completed | Grafana ops dashboard asset + links panel, wired into observability pack/export checks. |
| OBS-PORTAL-002 | pending | Add read-only `status-portal` endpoint aggregating actuator health + readiness gate summary. |
| OBS-PORTAL-003 | pending | Add lightweight frontend status page + basic auth gate + runbook links. |
| OBS-PORTAL-004 | pending | Add alert badges (firing counts) + incident history view. |

## OBS-PORTAL-001 Notes
- Added Grafana dashboard file: `ops/observability/grafana/log-008-mvp2-ops-portal-dashboard.json`.
- Included dashboard export in `scripts/run_demo_observability_stack.sh`.
- Extended `scripts/validate_observability_pack.py` to validate dashboard presence and basic schema.
- Updated `ops/observability/README.md` usage with dashboard import guidance.

## Verification Commands

```bash
python3 scripts/validate_observability_pack.py
./scripts/check_observability_query_pack_consistency.sh
```

## Deferred to OBS-PORTAL-002+
- No new runtime service in slice 001.
- No auth/session model in slice 001.
- No live alertmanager integration in slice 001.
