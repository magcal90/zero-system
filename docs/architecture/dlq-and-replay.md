# Failure, DLQ, and Replay Strategy (Kafka)

## Topics & DLQs
For each topic, create `.dlq`:
- zero.wagering.cmd.v1 → zero.wagering.cmd.v1.dlq
- zero.wallet.evt.v1 → zero.wallet.evt.v1.dlq
- zero.pool.evt.v1 → zero.pool.evt.v1.dlq
- zero.settlement.evt.v1 → zero.settlement.evt.v1.dlq
- zero.event.evt.v1 → zero.event.evt.v1.dlq

Use `docs/contracts/events/event-catalog.yaml` as the source of active topics.

## Retention
Primary: 7d, DLQ: 30d. Consider compaction where keys are idempotent.

## Producers
Transactional Outbox; at-least-once.

## Consumers
Idempotent; bounded retries (e.g., 5), then DLQ; schema validation.

## Replay
1) Root cause fixed
2) Move DLQ → quarantine
3) Dry-run consumers against quarantine
4) Then replay to original or call compensations

## Observability
Lag dashboards, DLQ alerts, traceId propagation.

## Local Diagnostics
Use the local Kafka diagnostics to validate active topics and expected DLQs:

```bash
./scripts/check_event_pipeline.sh --strict
```

For the INT-001 bounded workflow:

```bash
./scripts/check_event_pipeline.sh --int001
```

These checks derive expected topics from `docs/contracts/events/event-catalog.yaml` or the INT-001 subset, then report:
- connector health
- expected `.dlq` topic existence
- whether any expected `.dlq` topic has accumulated messages

## Local Replay Tooling
Use the local replay helper for bounded operator recovery flows:

```bash
./scripts/dlq_replay.sh list --strict
./scripts/dlq_replay.sh sample zero.wallet.cmd.v1.dlq --max-messages 5
./scripts/dlq_replay.sh sample zero.wallet.cmd.v1.dlq --match req-int001-1 --max-messages 5
./scripts/dlq_replay.sh replay zero.wallet.cmd.v1.dlq --to quarantine --max-messages 10
./scripts/dlq_replay.sh replay zero.wallet.cmd.v1.dlq --to quarantine --match req-int001-1 --max-messages 10
./scripts/dlq_replay.sh replay zero.wallet.cmd.v1.dlq --to original --max-messages 10 --execute
```

Behavior:
- `list` reports expected DLQ topic existence and message counts.
- `sample` prints a bounded sample from a specific DLQ topic.
- `replay` is dry-run by default; `--execute` is required to actually publish messages.
- `--match <text>` filters by substring across the sampled `key<TAB>value` line so local replay can target a specific correlation id, request id, bet id, or key.
- `--to quarantine` targets `<dlq-topic>.quarantine`.
- `--to original` strips the trailing `.dlq` suffix and republishes to the original topic.
- Successful `seed-test` and `replay --execute` runs append a local NDJSON audit record to `/tmp/zero-dlq-replay-audit.ndjson` by default. Override with `DLQ_REPLAY_AUDIT_FILE`.
- `purge-devtest <topic>` safely resets a dev-only topic containing `.devtest.` so replay verification can restart from an empty topic.
- `audit` reads the local replay audit file and supports bounded filtering without requiring Kafka.
- `audit --summary` prints grouped entry counts and message totals by action and topic with the latest recorded timestamp.
- `audit --summary-json` prints the grouped summary view as machine-readable JSON.
- `audit --summary-jsonl` prints the grouped summary view as newline-delimited JSON rows.
- `audit --summary-json-pretty` indents JSON emitted by `--summary-json` or `--summary-jsonl`.
- `audit --summary-by action|topic|operator|target-mode|repo-revision` changes the grouping used by `--summary`.
- `audit --summary-sort key|entries|messages` changes the ordering used by `--summary`.
- `audit --summary-top <N>` limits grouped summary rows after sorting.
- `audit --summary-min-entries <N>` suppresses summary groups below the given entry count.
- `audit --summary-max-entries <N>` suppresses summary groups above the given entry count.
- `audit --summary-min-messages <N>` suppresses summary groups below the given message total.
- `audit --summary-max-messages <N>` suppresses summary groups above the given message total.
- `audit --summary-include-latest` adds each group's latest `recordedAt` to summary rows.
- `audit --summary-include-oldest` adds each group's earliest `recordedAt` to summary rows.
- `audit --summary-include-span` adds each group's `oldest..latest` window to summary rows.
- `audit --summary-include-share` adds each group's matched entry and message percentage to summary rows.
- `audit --summary-no-header` omits the audit metadata preamble for summary output.
- `audit --summary-hide-footer` suppresses the compact summary footer in headerless mode.
- `audit --summary-hide-group-counts` suppresses the `groups shown` line in summary output.
- `audit --summary-hide-title` suppresses summary section titles.
- `audit --summary-hide-breaks` suppresses blank separator lines in summary output.
- `audit --summary-hide-indent` suppresses leading indentation on summary rows.
- `audit --summary-separator <text>` appends a fixed separator to each summary row.
- `audit --summary-plain-values` removes `entries=` and `messages=` labels from summary rows.
- `audit --summary-value-delimiter <text>` changes the delimiter used by `--summary-plain-values`.
- `audit --summary-no-header` also suppresses the trailing global latest line unless `--summary-hide-global-latest` is set explicitly for clarity in logs.
- Headerless summaries print a compact `Summary groups total:` footer instead of the full audit preamble.
- `audit --summary-hide-global-latest` suppresses the trailing global latest line.
- When `--summary-top` truncates output, the summary reports how many groups were omitted.
- When summary thresholds remove groups before rendering, the summary reports how many groups were filtered out by those thresholds.
- Summary output now includes a `groups shown: X of Y eligible (Z total)` line for each grouped section.
- `audit --csv` prints filtered entries as CSV for quick export.
- `audit --count-only` prints only the matched entry count for shell checks.
- `audit --message-count-only` prints the summed message volume for matched entries.
- `audit --latest` prints only the newest matching entry.
- `audit --oldest` prints only the earliest matching entry.
- `audit --source-topic <topic>` filters by exact source topic.
- `audit --target-topic <topic>` filters by exact target topic.
- `audit --target-mode <mode>` filters by exact target mode.
- `audit --match-text <text>` filters by the recorded exact `matchText` value.
- `audit --seed-key <text>` filters by the recorded exact `seedKey` value.
- `audit --has-target-topic true|false` filters by whether `targetTopic` is present.
- `audit --has-match-text true|false` filters by whether `matchText` is present.
- `audit --has-seed-key true|false` filters by whether `seedKey` is present.
- `audit --preserves-keys true|false` filters by the recorded key-preservation capability.
- `audit --preserves-headers true|false` filters by the recorded header-preservation capability.
- `audit --message-count-min <N>` filters by minimum recorded message volume.
- `audit --message-count-max <N>` filters by maximum recorded message volume.
- `audit --operator <user>` filters by the recorded operator.
- `audit --repo-revision <sha>` filters by the recorded repo revision.
- `audit --since <ISO-8601>` filters entries to a recent time window.
- `audit --until <ISO-8601>` adds an upper bound for time-window filtering.
- `audit --last-hours <N>` derives a recent time window without typing timestamps.
- `audit --fail-if-found` exits non-zero when matching entries exist.
- Audit entries include the local repo revision and operator username for provenance.

Local-only limitation:
- The helper preserves Kafka keys when present.
- Kafka headers are not preserved by this bounded local tool.
- Use it for local diagnostics and developer recovery only, not as a production replay mechanism.

## Local Non-Empty Verification
To validate replay against a non-empty DLQ without polluting the expected runtime DLQ set, use a temporary dev-only topic:

```bash
./scripts/dlq_replay.sh purge-devtest zero.wallet.cmd.v1.devtest.dlq
./scripts/dlq_replay.sh purge-devtest zero.wallet.cmd.v1.devtest.dlq.quarantine
./scripts/dlq_replay.sh seed-test zero.wallet.cmd.v1.devtest.dlq --key acct-seed-1
./scripts/dlq_replay.sh sample zero.wallet.cmd.v1.devtest.dlq --match manual-corr-seed-1 --max-messages 5
./scripts/dlq_replay.sh replay zero.wallet.cmd.v1.devtest.dlq --to quarantine --match manual-corr-seed-1 --max-messages 5 --execute
./scripts/dlq_replay.sh sample zero.wallet.cmd.v1.devtest.dlq.quarantine --match acct-seed-1 --max-messages 5
```

The dev-only topic pattern avoids turning strict DLQ health checks red during replay verification.

Inspect the local audit trail with:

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
