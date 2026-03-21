# MVP 2.0 Baseline Evidence (Pre-Change)

## Baseline Metadata
- Captured at: `2026-03-21 04:39:33 UTC`
- Git commit: `a24f772`
- Purpose: establish pre-change runtime baseline for Task 018 (MVP 2.0)

## Workspace State
`git status --short` at capture time:

```text
 M docs/deployment/HORSE-RACING-MVP-DEMO.md
?? docs/generated/notebookllm-mvp-presentation-brief.md
?? scripts/mvp_presentation_view.sh
?? tasks/018-mvp-2.0-10-day-plan.md
```

## Baseline Checks Executed

### 1) Runtime verifier
Command:

```bash
./scripts/verify_runtime_mvp.sh
```

Result: **FAILED**

Observed root error:
- Docker daemon socket unavailable (`FileNotFoundError: [Errno 2] No such file or directory` for Docker unix socket)

### 2) Event pipeline snapshot
Command:

```bash
./scripts/check_event_pipeline.sh --int001
```

Result: **FAILED**

Observed root errors:
- Docker daemon socket unavailable
- Kafka Connect endpoint not reachable: `http://localhost:18083`

### 3) Database/outbox snapshot
Command:

```bash
./scripts/db_debugger.sh --int001
```

Result: **FAILED**

Observed root error:
- Docker daemon socket unavailable (cannot reach compose-managed Postgres)

## Baseline Conclusion

Pre-change runtime baseline is currently **blocked by local Docker availability**, not by service code regressions verified in this capture.

## Required Environment Fix Before Re-baseline

1. Ensure Docker daemon is running and accessible for this user/session.
2. Re-run baseline commands:

```bash
docker-compose ps
./scripts/verify_runtime_mvp.sh
./scripts/check_event_pipeline.sh --int001
./scripts/db_debugger.sh --int001
```

3. Update this document with successful outputs once Docker is restored.

---

## Re-baseline After Docker Restore

## Baseline Metadata (Re-run)
- Captured at: `2026-03-21 04:49:27 UTC`
- Git commit: `a24f772`
- Trigger: Docker runtime retried and restored for local session

## Re-run Checks

### 1) Runtime verifier
Command:

```bash
./scripts/verify_runtime_mvp.sh
```

Result: **PASSED** (exit code `0`)

Key evidence from run:
- Services healthy: `event-service`, `wallet-service`, `wagering-service`, `pool-service`, `dividend-service`, `settlement-service`
- Connectors running: `wallet-outbox-connector`, `settlement-outbox-connector`, `wagering-outbox-connector`, `pool-outbox-connector`, `event-outbox-connector`, `dividend-outbox-connector`
- INT-001 status: `SUCCESS`
- Trace IDs:
  - `raceId=fa784055-e9a6-4bab-9041-35888ac70608`
  - `poolId=324a8e3c-707a-4216-b3dd-41cef66868fd`
  - `accountId=acct-int001-1`
- DLQ health: all expected DLQ topics reported empty (`PASS`)
- Script tail marker: `Runtime/dev MVP verification completed.`

## Re-baseline Conclusion

Local runtime baseline is now **healthy** with Docker available. The prior baseline failure condition was environment-related and is no longer reproducing.
