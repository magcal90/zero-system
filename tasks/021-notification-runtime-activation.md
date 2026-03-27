# Task 021: MVP 2.0 WS-3 Notification Runtime Activation

## Status
Completed on 2026-03-27.

## Goal
Activate notification flow in compose runtime and prove event-driven notification dispatch for at least one meaningful user/admin scenario.

## Scope
- Include `notification-service` in MVP runtime profile.
- Confirm topic subscriptions and consumer lifecycle health.
- Implement at least one concrete template flow for settlement/workflow outcome.
- Provide inspectable delivery proof (log sink, webhook sink, or simulator).

## Source Of Truth
1. `tasks/018-mvp-2.0-10-day-plan.md` (WS-3)
2. `docker-compose.yml`
3. `docs/contracts/events/`
4. `docs/deployment/HORSE-RACING-MVP-DEMO.md`

## Deliverables
- Compose/runtime config changes to run `notification-service`.
- Notification consumer/handler mapping for selected event(s).
- Demo evidence showing event consumed and notification emitted.
- Updated runbook steps for operating notification flow.

## Verification
- `docker compose ps`
- `./scripts/verify_runtime_mvp.sh` (plus notification checks)
- `./scripts/check_event_pipeline.sh --int001`
- `./scripts/run_notification_runtime_proof.sh`

Verification note:
- Runtime proof was executed successfully on 2026-03-27 using `./scripts/run_notification_runtime_proof.sh` with compose runtime access, producing `/tmp/notif-proof-result.json`.

## Stop Conditions
- Service runs but does not consume configured topics.
- Notification emission cannot be demonstrated from runtime evidence.
- Runtime activation introduces instability in existing MVP happy path.
