# Debezium CDC Outbox Runbook

## Scope
This runbook defines the local Debezium CDC outbox standard for services that emit integration events from PostgreSQL to Kafka.

- Canonical source table: `public.outbox_event`
- Connector: Kafka Connect + Debezium Postgres connector
- SMT: Debezium Outbox Event Router
- Event encoding: JSON payload from outbox `payload` column
- Non-goal: protobuf-over-Kafka for CDC (gRPC/protobuf remains for service-to-service RPC)

Current local connector inventory:
- `event-service` via [`event-outbox.json`](../infra/debezium/connectors/event-outbox.json)
- `wagering-service` via [`wagering-outbox.json`](../infra/debezium/connectors/wagering-outbox.json)
- `pool-service` via [`pool-outbox.json`](../infra/debezium/connectors/pool-outbox.json)
- `dividend-service` via [`dividend-outbox.json`](../infra/debezium/connectors/dividend-outbox.json)
- `wallet-service` via [`wallet-outbox.json`](../infra/debezium/connectors/wallet-outbox.json)
- `settlement-service` via [`settlement-outbox.json`](../infra/debezium/connectors/settlement-outbox.json)

Target rule:
- Every service that emits integration events must eventually appear in [`infra/debezium/connectors/manifest.yaml`](../infra/debezium/connectors/manifest.yaml) with active Debezium connector wiring.
- `event-service`, `wagering-service`, `pool-service`, `dividend-service`, `wallet-service`, and `settlement-service` are active in the current local runtime.

## Prerequisites
- Docker + Docker Compose plugin
- `curl`
- `python3` (used by connector scripts)

## 1) Start stack
```bash
docker compose up -d
```

Important for existing local volumes:
- The Postgres init SQL runs only on first database initialization.
- If your existing `zero-postgres-data` volume predates wallet DB creation, recreate once:
```bash
docker compose down -v
docker compose up -d
```

## 2) Wait for Kafka Connect
```bash
curl -fsS http://localhost:18083/connectors
```
Expected: `[]` or a JSON connector list.

Kafka Connect is mandatory for a complete INT-001 run. Without it, CDC/outbox verification is incomplete and the run is partial only.

## 3) Register active outbox connectors
```bash
CONNECTOR_FILE=./infra/debezium/connectors/event-outbox.json ./infra/debezium/scripts/register-wallet-connector.sh
CONNECTOR_FILE=./infra/debezium/connectors/wagering-outbox.json ./infra/debezium/scripts/register-wallet-connector.sh
CONNECTOR_FILE=./infra/debezium/connectors/pool-outbox.json ./infra/debezium/scripts/register-wallet-connector.sh
CONNECTOR_FILE=./infra/debezium/connectors/dividend-outbox.json ./infra/debezium/scripts/register-wallet-connector.sh
./infra/debezium/scripts/register-wallet-connector.sh
CONNECTOR_FILE=./infra/debezium/connectors/settlement-outbox.json ./infra/debezium/scripts/register-wallet-connector.sh
```

Idempotent behavior:
- Creates connector if missing.
- Updates connector if it already exists.

## 4) Verify connectors are RUNNING
```bash
CONNECTOR_FILE=./infra/debezium/connectors/event-outbox.json ./infra/debezium/scripts/status-wallet-connector.sh
CONNECTOR_FILE=./infra/debezium/connectors/wagering-outbox.json ./infra/debezium/scripts/status-wallet-connector.sh
CONNECTOR_FILE=./infra/debezium/connectors/pool-outbox.json ./infra/debezium/scripts/status-wallet-connector.sh
CONNECTOR_FILE=./infra/debezium/connectors/dividend-outbox.json ./infra/debezium/scripts/status-wallet-connector.sh
./infra/debezium/scripts/status-wallet-connector.sh
CONNECTOR_FILE=./infra/debezium/connectors/settlement-outbox.json ./infra/debezium/scripts/status-wallet-connector.sh
```
Expected fields include connector/task states as `RUNNING`.

## 5) Verify events reach Kafka

Option A: trigger wallet operation through existing service flow that writes to `outbox_event`.

Option B: insert a test outbox row directly:
```bash
docker compose exec -T postgres psql -U wallet_service -d wallet_service -c "
INSERT INTO public.outbox_event (
  id, aggregate_type, aggregate_id, event_type, topic, payload, headers, created_at
) VALUES (
  '11111111-1111-1111-1111-111111111111',
  'wallet',
  'wallet-local-1',
  'account.wallet.debited.v1',
  'zero.wallet.evt.v1',
  '{\"eventType\":\"account.wallet.debited.v1\",\"walletId\":\"wallet-local-1\",\"amount\":15.50}',
  '{\"correlationId\":\"manual-corr-1\"}',
  NOW()
);"
```

Consume the routed topic from Kafka:
```bash
docker compose exec -T kafka kafka-console-consumer.sh \
  --bootstrap-server kafka:9092 \
  --topic zero.wallet.evt.v1 \
  --from-beginning \
  --max-messages 1
```

Expected output (example):
```json
{"eventType":"account.wallet.debited.v1","walletId":"wallet-local-1","amount":15.50}
```

Check the active topics, connector state, and expected DLQ topics:
```bash
./scripts/check_event_pipeline.sh --strict
```

Connector lag thresholds are enforced from Debezium replication slots:
- `CONNECTOR_LAG_WARN_BYTES` (default `16777216`, 16 MiB)
- `CONNECTOR_LAG_FAIL_BYTES` (default `67108864`, 64 MiB)

Override example:
```bash
CONNECTOR_LAG_WARN_BYTES=8388608 CONNECTOR_LAG_FAIL_BYTES=33554432 ./scripts/check_event_pipeline.sh --strict
```

Interpretation:
- `WARN`: connector slot lag is above warn threshold (investigate throughput/backlog).
- `FAIL`: connector slot lag is above fail threshold, or expected slot is missing in strict mode.
- In `--int001` mode these failures fail the gate.

For the bounded local happy path, use:
```bash
./scripts/check_event_pipeline.sh --int001
```

For the full local runtime/dev MVP smoke path, use:
```bash
./scripts/verify_runtime_mvp.sh
```

This runs:
- `./scripts/run_int001_happy_path.sh`
- `./scripts/check_event_pipeline.sh --int001`
- `./scripts/debug_system.sh --int001`
- `./scripts/reconcile_pool_requested_sagas.sh --int001`

Use `--skip-happy-path` when the local stack is already up and you only want to re-run the bounded diagnostics.

`--int001` enables strict checks for the INT-001 topic subset and fails if:
- required Debezium connectors are not `RUNNING`
- expected `.dlq` topics are missing
- any expected `.dlq` topic contains messages

The expected connector list is derived from [`infra/debezium/connectors/manifest.yaml`](../infra/debezium/connectors/manifest.yaml).

If a bounded local DLQ requires inspection or replay:
```bash
./scripts/dlq_replay.sh list --strict
./scripts/dlq_replay.sh sample zero.wallet.cmd.v1.dlq --max-messages 5
./scripts/dlq_replay.sh sample zero.wallet.cmd.v1.dlq --match req-int001-1 --max-messages 5
./scripts/dlq_replay.sh replay zero.wallet.cmd.v1.dlq --to quarantine --max-messages 10
./scripts/dlq_replay.sh replay zero.wallet.cmd.v1.dlq --to quarantine --match req-int001-1 --max-messages 10
./scripts/dlq_replay.sh replay zero.wallet.cmd.v1.dlq --to original --max-messages 10 --execute
```

Notes:
- Replay is dry-run by default; `--execute` is required to publish.
- Quarantine targets `<dlq-topic>.quarantine`.
- `--match <text>` narrows sampling or replay to records containing a known identifier in the sampled `key<TAB>value` line.
- This helper is intended for local diagnostics, preserves Kafka keys, and does not preserve headers.
- Successful `seed-test` and `replay --execute` runs append a local audit record to `/tmp/zero-dlq-replay-audit.ndjson` by default. Override with `DLQ_REPLAY_AUDIT_FILE`.
- `purge-devtest <topic>` safely resets a topic containing `.devtest.` so replay verification can restart from a clean local topic.
- Audit entries include the local repo revision and operator username.

For end-to-end local verification against a non-empty DLQ, prefer a temporary dev-only topic:
```bash
./scripts/dlq_replay.sh purge-devtest zero.wallet.cmd.v1.devtest.dlq
./scripts/dlq_replay.sh purge-devtest zero.wallet.cmd.v1.devtest.dlq.quarantine
./scripts/dlq_replay.sh seed-test zero.wallet.cmd.v1.devtest.dlq --key acct-seed-1
./scripts/dlq_replay.sh sample zero.wallet.cmd.v1.devtest.dlq --match manual-corr-seed-1 --max-messages 5
./scripts/dlq_replay.sh replay zero.wallet.cmd.v1.devtest.dlq --to quarantine --match manual-corr-seed-1 --max-messages 5 --execute
./scripts/dlq_replay.sh sample zero.wallet.cmd.v1.devtest.dlq.quarantine --match acct-seed-1 --max-messages 5
```

This keeps the expected `.dlq` topics used by strict health checks empty while replay behavior is being validated.

Inspect recent replay decisions locally with:
```bash
tail -n 20 /tmp/zero-dlq-replay-audit.ndjson
./scripts/dlq_replay.sh audit --limit 20
./scripts/dlq_replay.sh audit --action replay_execute --topic zero.wallet.cmd.v1.devtest.dlq
./scripts/dlq_replay.sh audit --source-topic zero.wallet.cmd.v1.devtest.dlq
./scripts/dlq_replay.sh audit --target-topic zero.wallet.cmd.v1.devtest.dlq.quarantine
./scripts/dlq_replay.sh audit --target-mode quarantine
./scripts/dlq_replay.sh audit --match-text manual-corr-seed-1
./scripts/dlq_replay.sh audit --seed-key acct-seed-1
./scripts/dlq_replay.sh audit --has-target-topic true --has-match-text true --has-seed-key false
./scripts/dlq_replay.sh audit --preserves-keys true --preserves-headers false
./scripts/dlq_replay.sh audit --message-count-min 1 --message-count-max 5
./scripts/dlq_replay.sh audit --operator magcyh --repo-revision a7695b0
./scripts/dlq_replay.sh audit --last-hours 4 --limit 20
./scripts/dlq_replay.sh audit --since 2026-03-12T00:00:00Z --limit 20
./scripts/dlq_replay.sh audit --since 2026-03-12T00:00:00Z --until 2026-03-12T01:00:00Z --limit 20
./scripts/dlq_replay.sh audit --csv --limit 20
./scripts/dlq_replay.sh audit --action replay_execute --latest
./scripts/dlq_replay.sh audit --action replay_execute --oldest
./scripts/dlq_replay.sh audit --action replay_execute --count-only
./scripts/dlq_replay.sh audit --action replay_execute --message-count-only
./scripts/dlq_replay.sh audit --action replay_execute --since 2026-03-12T00:00:00Z --fail-if-found
./scripts/dlq_replay.sh audit --summary --limit 50
./scripts/dlq_replay.sh audit --summary --summary-by operator --limit 50
./scripts/dlq_replay.sh audit --summary --summary-by operator --summary-sort messages --limit 50
./scripts/dlq_replay.sh audit --summary --summary-by operator --summary-sort messages --summary-top 3 --limit 50
./scripts/dlq_replay.sh audit --summary-json --summary-by operator --summary-sort messages --summary-top 3 --limit 50
./scripts/dlq_replay.sh audit --summary-json --summary-json-pretty --summary-by operator --summary-sort messages --summary-top 3 --limit 50
./scripts/dlq_replay.sh audit --summary-jsonl --summary-by operator --summary-sort messages --summary-top 3 --limit 50
./scripts/dlq_replay.sh audit --summary-jsonl --summary-json-pretty --summary-by operator --summary-sort messages --summary-top 3 --limit 50
./scripts/dlq_replay.sh audit --summary --summary-by operator --summary-min-entries 2 --limit 50
./scripts/dlq_replay.sh audit --summary --summary-by operator --summary-max-entries 2 --limit 50
./scripts/dlq_replay.sh audit --summary --summary-by operator --summary-min-messages 5 --limit 50
./scripts/dlq_replay.sh audit --summary --summary-by operator --summary-max-messages 5 --limit 50
./scripts/dlq_replay.sh audit --summary --summary-by operator --summary-include-latest --limit 50
./scripts/dlq_replay.sh audit --summary --summary-by operator --summary-include-oldest --limit 50
./scripts/dlq_replay.sh audit --summary --summary-by operator --summary-include-span --limit 50
./scripts/dlq_replay.sh audit --summary --summary-by operator --summary-include-share --limit 50
./scripts/dlq_replay.sh audit --summary --summary-by operator --summary-no-header --limit 50
./scripts/dlq_replay.sh audit --summary --summary-by operator --summary-no-header --summary-hide-footer --limit 50
./scripts/dlq_replay.sh audit --summary --summary-by operator --summary-no-header --summary-hide-footer --summary-hide-group-counts --limit 50
./scripts/dlq_replay.sh audit --summary --summary-by operator --summary-no-header --summary-hide-footer --summary-hide-group-counts --summary-hide-title --limit 50
./scripts/dlq_replay.sh audit --summary --summary-by operator --summary-no-header --summary-hide-footer --summary-hide-group-counts --summary-hide-title --summary-hide-breaks --limit 50
./scripts/dlq_replay.sh audit --summary --summary-by operator --summary-no-header --summary-hide-footer --summary-hide-group-counts --summary-hide-title --summary-hide-breaks --summary-hide-indent --limit 50
./scripts/dlq_replay.sh audit --summary --summary-by operator --summary-no-header --summary-hide-footer --summary-hide-group-counts --summary-hide-title --summary-hide-breaks --summary-hide-indent --summary-separator ';' --limit 50
./scripts/dlq_replay.sh audit --summary --summary-by operator --summary-no-header --summary-hide-footer --summary-hide-group-counts --summary-hide-title --summary-hide-breaks --summary-hide-indent --summary-plain-values --limit 50
./scripts/dlq_replay.sh audit --summary --summary-by operator --summary-no-header --summary-hide-footer --summary-hide-group-counts --summary-hide-title --summary-hide-breaks --summary-hide-indent --summary-plain-values --summary-value-delimiter '|' --limit 50
./scripts/dlq_replay.sh audit --summary --summary-by operator --summary-include-latest --summary-hide-global-latest --limit 50
```

When `--summary-top` truncates output, the summary prints how many grouped rows were omitted.
When summary thresholds remove groups before rendering, the summary prints how many groups were filtered out by those thresholds.
Summary output also prints `groups shown: X of Y eligible (Z total)` for each grouped section.
Headerless summary mode prints a compact `Summary groups total:` footer instead of the full audit preamble.
Headerless summary mode also suppresses the trailing global latest line by default.

For stale PlaceBet sagas that are stuck in `POOL_REQUESTED`, use the report-only reconciler before issuing any manual refund:
```bash
./scripts/reconcile_pool_requested_sagas.sh --older-than-minutes 15
./scripts/reconcile_pool_requested_sagas.sh --int001
./scripts/reconcile_pool_requested_sagas.sh --ticket-id ticket-int001-1
```

Interpret the recommendations conservatively:
- `REPLAY_OR_TRACE_FIRST`: wallet was debited and the pool request is no longer pending; inspect/replay `zero.pool.evt.v1` or its `.dlq` before refunding.
- `TRACE_POOL_BACKLOG`: the bet is still present in `pool_pending_bet`; inspect pool processing before compensation.
- `TRACE_WALLET_FIRST`: saga/ticket drift exists because no matching debit was found for the wallet reference.
- `INVESTIGATE_STATE_DRIFT`: the ticket already left `PENDING`, so repair wagering state before any money movement.

### DLQ auto-triage summary (v2)
Use the triage helper to classify sampled DLQ messages by reason:
```bash
./scripts/dlq_triage_summary.sh --int001
./scripts/dlq_triage_summary.sh --topic zero.wallet.cmd.v1.dlq --max-messages 200
./scripts/dlq_triage_summary.sh --topic zero.wallet.cmd.v1.dlq --json
```

Reason classification prefers explicit fields (`errorReason`, `reason`, `metadata.reason`) and falls back to pattern categories:
- `VALIDATION_ERROR`
- `WALLET_NOT_FOUND`
- `INSUFFICIENT_FUNDS`
- `DUPLICATE`
- `TIMEOUT`
- `ORDERING`
- `IDEMPOTENCY`
- `UNKNOWN`

## 6) Connector management scripts
```bash
./infra/debezium/scripts/register-wallet-connector.sh
./infra/debezium/scripts/update-wallet-connector.sh
./infra/debezium/scripts/status-wallet-connector.sh
./infra/debezium/scripts/delete-wallet-connector.sh
```

Optional override:
```bash
CONNECT_URL=http://localhost:18083 ./infra/debezium/scripts/status-wallet-connector.sh
```

## Notes and assumptions
- Postgres logical decoding is enabled via container command flags:
  - `wal_level=logical`
  - `max_replication_slots=10`
  - `max_wal_senders=10`
- Connector currently uses local superuser credentials (`postgres/postgres`) for replication in dev.
- Connector captures only `public.outbox_event` using `table.include.list`.
- Final Kafka topic is taken directly from outbox `topic` column via SMT `route.by.field=topic`.
