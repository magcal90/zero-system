# INT-001 Minimum Bootstrap

## Scope
This bootstrap covers only the INT-001 minimum stack:
- `event-service`
- `wallet-service`
- `wagering-service`
- `pool-service`
- `dividend-service`
- `settlement-service`
- `notification-service`
- `event-info-service`
- `online-sale-service`
- `postgres`
- `kafka`
- `connect`

Out of scope for this slice:
- `orchestrator-service`
- rectification test paths

## Startup Order
1. `postgres`
2. `kafka`
3. `connect`
4. register and verify the active Debezium outbox connectors (`event-service`, `wagering-service`, `pool-service`, `dividend-service`, `wallet-service`, `settlement-service`)
5. create canonical topics (idempotent)
6. `event-service`
7. `pool-service`
8. `wallet-service`
9. `wagering-service`
10. `dividend-service`
11. `settlement-service`
12. `notification-service`
13. `event-info-service`
14. `online-sale-service`

Kafka Connect is mandatory for a complete INT-001 run. Without it, CDC/outbox verification is incomplete and the run is partial only.

Current local INT-001 connector scope:
- `event-service`
- `wagering-service`
- `pool-service`
- `dividend-service`
- `wallet-service`
- `settlement-service`

Target architecture scope:
- every service that emits integration events should use the same CDC Debezium outbox pattern
- non-INT-001 emitters remain outside the current local connector set until they migrate

## One-command Happy Path
Run:

```bash
./scripts/run_int001_happy_path.sh
```

For the broader runtime/dev MVP smoke check, run:

```bash
./scripts/verify_runtime_mvp.sh
```

That wrapper:
- executes the INT-001 happy path from a clean local stack
- runs strict Kafka/DLQ health checks for the bounded topic set
- runs the existing database/artifact debugger
- prints the stale `POOL_REQUESTED` reconciliation report for the INT-001 identifiers

What the script does:
1. Starts infra and service subset with `docker compose`, including Kafka Connect.
2. Waits for Kafka Connect readiness.
3. Registers the active Debezium outbox connectors and verifies they are `RUNNING`.
4. Creates required canonical Kafka topics and matching `.dlq` topics (idempotent).
5. Waits for service health endpoints.
6. Seeds one wallet account directly in `wallet_service` DB.
7. Creates one race in `event-service` with a `WIN` pool reference and opens it.
8. Creates and activates the matching `WIN` pool in `pool-service`.
9. Places one remote/account-wallet bet.
10. Closes race and publishes result.
11. Verifies the race result view reflects the published outcome.
12. Waits for settlement projection and verifies the winning bet payout.
13. Verifies wallet shows the ticket debit and the winning payout transaction, and that the final balance improved after the payout was applied.

The broader `verify_runtime_mvp.sh` wrapper then:
14. Confirms the active INT-001 Debezium connectors are `RUNNING` and expected `.dlq` topics are present and empty.
15. Dumps the bounded INT-001 database/artifact diagnostics.
16. Runs the report-only stale-saga reconciler for the INT-001 identifiers.

Artifacts produced:
- `/tmp/int001-race.json`
- `/tmp/int001-wallet.json`
- `/tmp/int001-settlement.json`

## Troubleshooting
- If service health checks timeout, run:
  - `docker compose logs <service-name> --tail=200`
- If Kafka Connect is not reachable or the connector is not `RUNNING`:
  - run `docker compose logs connect --tail=200`
  - run `./ops/debezium/scripts/status-wallet-connector.sh`
- If `./scripts/check_event_pipeline.sh --int001` reports missing DLQ topics:
  - rerun `./scripts/run_int001_happy_path.sh` to recreate the bounded topic set
  - verify `docker compose exec -T kafka /opt/kafka/bin/kafka-topics.sh --bootstrap-server kafka:9092 --list | grep '\.dlq$'`
- If wallet debit/credit is missing:
  - inspect `wallet-service`, `wagering-service`, `pool-service`, `dividend-service`, and `settlement-service` logs.
- If re-running with the same IDs causes conflicts:
  - remove containers + volumes (`docker compose down -v`) and rerun.
