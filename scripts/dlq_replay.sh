#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

BOOTSTRAP_SERVER="${BOOTSTRAP_SERVER:-kafka:9092}"
CONNECT_URL="${CONNECT_URL:-http://localhost:18083}"
MAX_MESSAGES="${MAX_MESSAGES:-10}"
AUDIT_FILE="${DLQ_REPLAY_AUDIT_FILE:-/tmp/zero-dlq-replay-audit.ndjson}"

COMMAND="${1:-}"
shift || true

INT001_MODE=0
STRICT_MODE=0
EXECUTE_MODE=0
SOURCE_TOPIC=""
TARGET_MODE="quarantine"
TARGET_TOPIC=""
MATCH_TEXT=""
SEED_MESSAGE=""
SEED_KEY=""
AUDIT_LIMIT=20
AUDIT_ACTION_FILTER=""
AUDIT_TOPIC_FILTER=""
AUDIT_SUMMARY=0
AUDIT_SUMMARY_BY=""
AUDIT_SUMMARY_SORT=""
AUDIT_SUMMARY_TOP=""
AUDIT_SUMMARY_MIN_ENTRIES=""
AUDIT_SUMMARY_MAX_ENTRIES=""
AUDIT_SUMMARY_MIN_MESSAGES=""
AUDIT_SUMMARY_MAX_MESSAGES=""
AUDIT_SUMMARY_INCLUDE_LATEST=0
AUDIT_SUMMARY_INCLUDE_OLDEST=0
AUDIT_SUMMARY_INCLUDE_SPAN=0
AUDIT_SUMMARY_NO_HEADER=0
AUDIT_SUMMARY_HIDE_FOOTER=0
AUDIT_SUMMARY_HIDE_GROUP_COUNTS=0
AUDIT_SUMMARY_HIDE_TITLE=0
AUDIT_SUMMARY_HIDE_BREAKS=0
AUDIT_SUMMARY_HIDE_INDENT=0
AUDIT_SUMMARY_SEPARATOR=""
AUDIT_SUMMARY_PLAIN_VALUES=0
AUDIT_SUMMARY_VALUE_DELIMITER=""
AUDIT_SUMMARY_HIDE_GLOBAL_LATEST=0
AUDIT_SINCE=""
AUDIT_UNTIL=""
AUDIT_FAIL_IF_FOUND=0
AUDIT_CSV=0
AUDIT_COUNT_ONLY=0
AUDIT_LAST_HOURS=""
AUDIT_MESSAGE_COUNT_ONLY=0
AUDIT_LATEST=0
AUDIT_OLDEST=0
AUDIT_OPERATOR_FILTER=""
AUDIT_REVISION_FILTER=""
AUDIT_TARGET_TOPIC_FILTER=""
AUDIT_SOURCE_TOPIC_FILTER=""
AUDIT_TARGET_MODE_FILTER=""
AUDIT_MATCH_TEXT_FILTER=""
AUDIT_SEED_KEY_FILTER=""
AUDIT_PRESERVES_KEYS_FILTER=""
AUDIT_PRESERVES_HEADERS_FILTER=""
AUDIT_MESSAGE_COUNT_MIN=""
AUDIT_MESSAGE_COUNT_MAX=""
AUDIT_HAS_TARGET_TOPIC_FILTER=""
AUDIT_HAS_MATCH_TEXT_FILTER=""
AUDIT_HAS_SEED_KEY_FILTER=""
AUDIT_SUMMARY_INCLUDE_SHARE=0
AUDIT_SUMMARY_JSON=0
AUDIT_SUMMARY_JSONL=0
AUDIT_SUMMARY_JSON_PRETTY=0

usage() {
  cat <<'EOF' >&2
Usage:
  scripts/dlq_replay.sh list [--int001] [--strict]
  scripts/dlq_replay.sh sample <dlq-topic> [--match TEXT] [--max-messages N]
  scripts/dlq_replay.sh replay <dlq-topic> [--to quarantine|original|<topic>] [--match TEXT] [--max-messages N] [--execute]
  scripts/dlq_replay.sh seed-test <dlq-topic> [--message TEXT] [--key TEXT]
  scripts/dlq_replay.sh purge-devtest <topic>
  scripts/dlq_replay.sh audit [--limit N] [--action ACTION] [--topic TOPIC] [--source-topic TOPIC] [--target-topic TOPIC] [--target-mode MODE] [--match-text TEXT] [--seed-key TEXT] [--has-target-topic true|false] [--has-match-text true|false] [--has-seed-key true|false] [--preserves-keys true|false] [--preserves-headers true|false] [--message-count-min N] [--message-count-max N] [--operator USER] [--repo-revision SHA] [--since ISO-8601] [--until ISO-8601] [--last-hours N] [--latest] [--oldest] [--summary] [--summary-json] [--summary-jsonl] [--summary-json-pretty] [--summary-by action|topic|operator|target-mode|repo-revision] [--summary-sort key|entries|messages] [--summary-top N] [--summary-min-entries N] [--summary-max-entries N] [--summary-min-messages N] [--summary-max-messages N] [--summary-include-latest] [--summary-include-oldest] [--summary-include-span] [--summary-include-share] [--summary-no-header] [--summary-hide-footer] [--summary-hide-group-counts] [--summary-hide-title] [--summary-hide-breaks] [--summary-hide-indent] [--summary-separator TEXT] [--summary-plain-values] [--summary-value-delimiter TEXT] [--summary-hide-global-latest] [--csv] [--count-only] [--message-count-only] [--fail-if-found]

Notes:
  - Replay is dry-run by default; pass --execute to actually produce messages.
  - Quarantine target defaults to <dlq-topic>.quarantine.
  - Original target strips the trailing .dlq suffix.
  - This local tool preserves Kafka keys when present; headers are not preserved.
  - --match performs substring filtering on the sampled key/value line.
  - seed-test writes a bounded JSON fixture into a local DLQ topic for verification.
  - purge-devtest deletes and recreates a dev-only topic containing .devtest. so seeded verification can start cleanly.
  - Successful execute-mode writes append a local audit record to $DLQ_REPLAY_AUDIT_FILE or /tmp/zero-dlq-replay-audit.ndjson.
  - audit reads the local NDJSON replay audit trail without requiring Kafka to be running.
  - audit --summary prints grouped counts instead of raw entries.
  - audit --summary-json prints grouped summary output as JSON.
  - audit --summary-jsonl prints grouped summary rows as newline-delimited JSON.
  - audit --summary-json-pretty indents JSON emitted by summary-json or summary-jsonl.
  - audit --csv prints filtered entries as CSV with a header row.
  - audit --count-only prints only the matched entry count.
  - audit --message-count-only prints only the summed messageCount across matched entries.
  - audit --latest returns only the newest matching entry.
  - audit --oldest returns only the earliest matching entry.
  - audit --source-topic filters by exact sourceTopic.
  - audit --target-topic filters by exact targetTopic.
  - audit --target-mode filters by exact targetMode.
  - audit --match-text filters by exact recorded matchText.
  - audit --seed-key filters by exact recorded seedKey.
  - audit --has-target-topic filters by whether targetTopic is present.
  - audit --has-match-text filters by whether matchText is present.
  - audit --has-seed-key filters by whether seedKey is present.
  - audit --preserves-keys filters by the recorded preservesKeys value.
  - audit --preserves-headers filters by the recorded preservesHeaders value.
  - audit --message-count-min filters by a minimum recorded messageCount.
  - audit --message-count-max filters by a maximum recorded messageCount.
  - audit --operator filters by audit record operator username.
  - audit --repo-revision filters by audit record repo revision.
  - audit --since filters by recordedAt timestamp.
  - audit --until filters by an upper recordedAt timestamp bound.
  - audit --last-hours derives a recent time window without typing timestamps.
  - audit --fail-if-found exits non-zero when any filtered entries remain.
  - audit --summary-by changes the grouping used by --summary.
  - audit --summary-sort changes the ordering used by --summary.
  - audit --summary-top limits grouped summary rows after sorting.
  - audit --summary-min-entries suppresses summary groups below an entry-count threshold.
  - audit --summary-max-entries suppresses summary groups above an entry-count threshold.
  - audit --summary-min-messages suppresses summary groups below a message-volume threshold.
  - audit --summary-max-messages suppresses summary groups above a message-volume threshold.
  - audit --summary-include-latest prints each group's latest recordedAt timestamp.
  - audit --summary-include-oldest prints each group's earliest recordedAt timestamp.
  - audit --summary-include-span prints each group's oldest..latest window.
  - audit --summary-include-share prints each group's matched entry/message share.
  - audit --summary-no-header omits the audit metadata preamble for summary output.
  - audit --summary-hide-footer suppresses the compact summary footer.
  - audit --summary-hide-group-counts suppresses the groups shown line in summary output.
  - audit --summary-hide-title suppresses summary section titles.
  - audit --summary-hide-breaks suppresses blank separator lines in summary output.
  - audit --summary-hide-indent suppresses the leading indentation on summary rows.
  - audit --summary-separator appends a fixed separator after each summary row.
  - audit --summary-plain-values removes field labels from summary rows.
  - audit --summary-value-delimiter changes the delimiter used by summary-plain-values.
  - audit --summary-hide-global-latest suppresses the trailing Latest entry line.
EOF
  exit 1
}

require_cmd() {
  if ! command -v "$1" >/dev/null 2>&1; then
    printf 'Missing required command: %s\n' "$1" >&2
    exit 1
  fi
}

compose_running() {
  docker compose exec -T "$1" true >/dev/null 2>&1
}

list_topics() {
  if [[ "$INT001_MODE" == "1" ]]; then
    cat <<'EOF'
zero.event.evt.v1
zero.wagering.evt.v1
zero.pool.evt.v1
zero.dividend.evt.v1
zero.settlement.evt.v1
zero.wallet.cmd.v1
zero.wallet.evt.v1
EOF
    return 0
  fi

  python3 - <<'PY'
from pathlib import Path
import re

catalog = Path("docs/contracts/events/event-catalog.yaml")
topics = []
for line in catalog.read_text(encoding="utf-8").splitlines():
    match = re.match(r"^\s+topic:\s*(\S+)\s*$", line)
    if match:
        topics.append(match.group(1))
for topic in sorted(dict.fromkeys(topics)):
    print(topic)
PY
}

list_dlq_topics() {
  while IFS= read -r topic; do
    [[ -n "$topic" ]] || continue
    printf '%s.dlq\n' "$topic"
  done < <(list_topics)
}

topic_exists() {
  local topic="$1"
  docker compose exec -T kafka /opt/kafka/bin/kafka-topics.sh \
    --bootstrap-server "$BOOTSTRAP_SERVER" \
    --describe \
    --topic "$topic" </dev/null >/dev/null 2>&1
}

raw_topic_message_count() {
  local topic="$1"
  docker compose exec -T kafka /opt/kafka/bin/kafka-get-offsets.sh \
    --bootstrap-server "$BOOTSTRAP_SERVER" \
    --topic "$topic" \
    --time -1 </dev/null 2>/dev/null | python3 -c '
import sys

total = 0
for line in sys.stdin:
    line = line.strip()
    if not line:
        continue
    try:
        total += int(line.rsplit(":", 1)[1])
    except (IndexError, ValueError):
        pass
print(total)
'
}

topic_message_count() {
  local topic="$1"
  local attempt
  local count
  local max_count=0

  for attempt in 1 2 3; do
    count="$(raw_topic_message_count "$topic")"
    if [[ "$count" -gt "$max_count" ]]; then
      max_count="$count"
    fi
    sleep 1
  done

  printf '%s\n' "$max_count"
}

resolve_target_topic() {
  local source="$1"
  case "$TARGET_MODE" in
    quarantine)
      TARGET_TOPIC="${source}.quarantine"
      ;;
    original)
      if [[ "$source" != *.dlq ]]; then
        printf 'Source topic %s is not a .dlq topic.\n' "$source" >&2
        exit 1
      fi
      TARGET_TOPIC="${source%.dlq}"
      ;;
    *)
      TARGET_TOPIC="$TARGET_MODE"
      ;;
  esac
}

ensure_topic() {
  local topic="$1"
  if topic_exists "$topic"; then
    return 0
  fi

  docker compose exec -T kafka /opt/kafka/bin/kafka-topics.sh \
    --bootstrap-server "$BOOTSTRAP_SERVER" \
    --create \
    --if-not-exists \
    --topic "$topic" \
    --partitions 3 \
    --replication-factor 1 </dev/null >/dev/null

  wait_for_topic "$topic"
}

wait_for_topic() {
  local topic="$1"
  local attempt
  for attempt in 1 2 3 4 5; do
    if topic_exists "$topic"; then
      return 0
    fi
    sleep 1
  done

  printf 'Topic did not become visible: %s\n' "$topic" >&2
  exit 1
}

wait_for_topic_absent() {
  local topic="$1"
  local attempt
  for attempt in 1 2 3 4 5; do
    if ! topic_exists "$topic"; then
      return 0
    fi
    sleep 1
  done

  printf 'Topic did not disappear: %s\n' "$topic" >&2
  exit 1
}

wait_for_minimum_count() {
  local topic="$1"
  local expected_min="$2"
  local attempt
  local count
  for attempt in 1 2 3 4 5; do
    count="$(topic_message_count "$topic")"
    if [[ "$count" -ge "$expected_min" ]]; then
      return 0
    fi
    sleep 1
  done

  printf 'Topic %s did not reach expected message count %s\n' "$topic" "$expected_min" >&2
  exit 1
}

consume_topic() {
  local topic="$1"
  local max_messages="$2"
  docker compose exec -T kafka /opt/kafka/bin/kafka-console-consumer.sh \
    --bootstrap-server "$BOOTSTRAP_SERVER" \
    --topic "$topic" \
    --from-beginning \
    --timeout-ms 2000 \
    --property print.key=true \
    --property key.separator=$'\t' \
    --max-messages "$max_messages" </dev/null 2>/dev/null || true
}

produce_file_to_topic() {
  local topic="$1"
  local input_file="$2"
  docker compose exec -T kafka /opt/kafka/bin/kafka-console-producer.sh \
    --bootstrap-server "$BOOTSTRAP_SERVER" \
    --topic "$topic" \
    --property parse.key=true \
    --property key.separator=$'\t' < "$input_file" >/dev/null
}

collect_messages() {
  local topic="$1"
  local max_messages="$2"
  local output_file="$3"
  local limit="$max_messages"

  if [[ "$max_messages" == "all" ]]; then
    limit="$(topic_message_count "$topic")"
  fi

  if [[ "$limit" == "0" ]]; then
    : > "$output_file"
    return 0
  fi

  consume_topic "$topic" "$limit" > "$output_file"
}

apply_match_filter() {
  local input_file="$1"
  local output_file="$2"

  if [[ -z "$MATCH_TEXT" ]]; then
    cp "$input_file" "$output_file"
    return 0
  fi

  MATCH_TEXT="$MATCH_TEXT" python3 - "$input_file" "$output_file" <<'PY'
from pathlib import Path
import os
import sys

source = Path(sys.argv[1])
target = Path(sys.argv[2])
needle = os.environ["MATCH_TEXT"]

with source.open("r", encoding="utf-8", errors="ignore") as src, target.open("w", encoding="utf-8") as dst:
    for line in src:
        if needle in line:
            dst.write(line)
PY
}

file_message_count() {
  local input_file="$1"
  python3 - "$input_file" <<'PY'
from pathlib import Path
import sys

path = Path(sys.argv[1])
count = 0
with path.open("r", encoding="utf-8", errors="ignore") as handle:
    for line in handle:
        if line.strip():
            count += 1
print(count)
PY
}

cleanup_temp_files() {
  rm -f "$@"
}

append_audit_entry() {
  local action="$1"
  local source_topic="$2"
  local target_topic="$3"
  local message_count="$4"
  local match_text="$5"
  local seed_key="$6"
  local audit_dir
  local repo_revision
  local operator_name

  audit_dir="$(dirname "$AUDIT_FILE")"
  mkdir -p "$audit_dir"
  repo_revision="$(git rev-parse --short HEAD 2>/dev/null || printf 'unknown')"
  operator_name="${USER:-unknown}"

  ACTION="$action" \
  SOURCE_TOPIC="$source_topic" \
  TARGET_TOPIC="$target_topic" \
  MESSAGE_COUNT="$message_count" \
  ENTRY_MATCH_TEXT="$match_text" \
  ENTRY_SEED_KEY="$seed_key" \
  AUDIT_FILE="$AUDIT_FILE" \
  TARGET_MODE="$TARGET_MODE" \
  REPO_REVISION="$repo_revision" \
  OPERATOR_NAME="$operator_name" \
  python3 - <<'PY'
from datetime import datetime, timedelta, timezone
from pathlib import Path
import json
import os

entry = {
    "recordedAt": datetime.now(timezone.utc).isoformat(),
    "action": os.environ["ACTION"],
    "sourceTopic": os.environ["SOURCE_TOPIC"],
    "targetTopic": os.environ["TARGET_TOPIC"] or None,
    "targetMode": os.environ["TARGET_MODE"] or None,
    "messageCount": int(os.environ["MESSAGE_COUNT"]),
    "matchText": os.environ["ENTRY_MATCH_TEXT"] or None,
    "seedKey": os.environ["ENTRY_SEED_KEY"] or None,
    "repoRevision": os.environ["REPO_REVISION"],
    "operator": os.environ["OPERATOR_NAME"],
    "preservesKeys": True,
    "preservesHeaders": False,
}

path = Path(os.environ["AUDIT_FILE"])
with path.open("a", encoding="utf-8") as handle:
    handle.write(json.dumps(entry, separators=(",", ":")) + "\n")
PY
}

show_connect_status() {
  if ! compose_running connect; then
    printf '[WARN] Kafka Connect is not running; replay tooling will inspect Kafka topics only.\n'
    return 0
  fi

  if curl -fsS "${CONNECT_URL}/connectors" >/dev/null 2>&1; then
    printf '[PASS] Kafka Connect reachable at %s\n' "$CONNECT_URL"
  else
    printf '[WARN] Kafka Connect not reachable at %s\n' "$CONNECT_URL"
  fi
}

parse_list_args() {
  while [[ $# -gt 0 ]]; do
    case "$1" in
      --int001)
        INT001_MODE=1
        STRICT_MODE=1
        ;;
      --strict)
        STRICT_MODE=1
        ;;
      *)
        usage
        ;;
    esac
    shift
  done
}

parse_sample_args() {
  [[ $# -ge 1 ]] || usage
  SOURCE_TOPIC="$1"
  shift
  while [[ $# -gt 0 ]]; do
    case "$1" in
      --match)
        shift
        [[ $# -gt 0 ]] || usage
        MATCH_TEXT="$1"
        ;;
      --max-messages)
        shift
        [[ $# -gt 0 ]] || usage
        MAX_MESSAGES="$1"
        ;;
      *)
        usage
        ;;
    esac
    shift
  done
}

parse_replay_args() {
  [[ $# -ge 1 ]] || usage
  SOURCE_TOPIC="$1"
  shift
  while [[ $# -gt 0 ]]; do
    case "$1" in
      --to)
        shift
        [[ $# -gt 0 ]] || usage
        TARGET_MODE="$1"
        ;;
      --match)
        shift
        [[ $# -gt 0 ]] || usage
        MATCH_TEXT="$1"
        ;;
      --max-messages)
        shift
        [[ $# -gt 0 ]] || usage
        MAX_MESSAGES="$1"
        ;;
      --execute)
        EXECUTE_MODE=1
        ;;
      *)
        usage
        ;;
    esac
    shift
  done
}

parse_seed_args() {
  [[ $# -ge 1 ]] || usage
  SOURCE_TOPIC="$1"
  shift
  while [[ $# -gt 0 ]]; do
    case "$1" in
      --message)
        shift
        [[ $# -gt 0 ]] || usage
        SEED_MESSAGE="$1"
        ;;
      --key)
        shift
        [[ $# -gt 0 ]] || usage
        SEED_KEY="$1"
        ;;
      *)
        usage
        ;;
    esac
    shift
  done
}

parse_purge_args() {
  [[ $# -eq 1 ]] || usage
  SOURCE_TOPIC="$1"
}

parse_audit_args() {
  while [[ $# -gt 0 ]]; do
    case "$1" in
      --limit)
        shift
        [[ $# -gt 0 ]] || usage
        AUDIT_LIMIT="$1"
        ;;
      --action)
        shift
        [[ $# -gt 0 ]] || usage
        AUDIT_ACTION_FILTER="$1"
        ;;
      --topic)
        shift
        [[ $# -gt 0 ]] || usage
        AUDIT_TOPIC_FILTER="$1"
        ;;
      --source-topic)
        shift
        [[ $# -gt 0 ]] || usage
        AUDIT_SOURCE_TOPIC_FILTER="$1"
        ;;
      --target-topic)
        shift
        [[ $# -gt 0 ]] || usage
        AUDIT_TARGET_TOPIC_FILTER="$1"
        ;;
      --target-mode)
        shift
        [[ $# -gt 0 ]] || usage
        AUDIT_TARGET_MODE_FILTER="$1"
        ;;
      --match-text)
        shift
        [[ $# -gt 0 ]] || usage
        AUDIT_MATCH_TEXT_FILTER="$1"
        ;;
      --seed-key)
        shift
        [[ $# -gt 0 ]] || usage
        AUDIT_SEED_KEY_FILTER="$1"
        ;;
      --has-target-topic)
        shift
        [[ $# -gt 0 ]] || usage
        AUDIT_HAS_TARGET_TOPIC_FILTER="$1"
        ;;
      --has-match-text)
        shift
        [[ $# -gt 0 ]] || usage
        AUDIT_HAS_MATCH_TEXT_FILTER="$1"
        ;;
      --has-seed-key)
        shift
        [[ $# -gt 0 ]] || usage
        AUDIT_HAS_SEED_KEY_FILTER="$1"
        ;;
      --preserves-keys)
        shift
        [[ $# -gt 0 ]] || usage
        AUDIT_PRESERVES_KEYS_FILTER="$1"
        ;;
      --preserves-headers)
        shift
        [[ $# -gt 0 ]] || usage
        AUDIT_PRESERVES_HEADERS_FILTER="$1"
        ;;
      --message-count-min)
        shift
        [[ $# -gt 0 ]] || usage
        AUDIT_MESSAGE_COUNT_MIN="$1"
        ;;
      --message-count-max)
        shift
        [[ $# -gt 0 ]] || usage
        AUDIT_MESSAGE_COUNT_MAX="$1"
        ;;
      --operator)
        shift
        [[ $# -gt 0 ]] || usage
        AUDIT_OPERATOR_FILTER="$1"
        ;;
      --repo-revision)
        shift
        [[ $# -gt 0 ]] || usage
        AUDIT_REVISION_FILTER="$1"
        ;;
      --since)
        shift
        [[ $# -gt 0 ]] || usage
        AUDIT_SINCE="$1"
        ;;
      --until)
        shift
        [[ $# -gt 0 ]] || usage
        AUDIT_UNTIL="$1"
        ;;
      --last-hours)
        shift
        [[ $# -gt 0 ]] || usage
        AUDIT_LAST_HOURS="$1"
        ;;
      --summary)
        AUDIT_SUMMARY=1
        ;;
      --summary-json)
        AUDIT_SUMMARY=1
        AUDIT_SUMMARY_JSON=1
        ;;
      --summary-jsonl)
        AUDIT_SUMMARY=1
        AUDIT_SUMMARY_JSONL=1
        ;;
      --summary-json-pretty)
        AUDIT_SUMMARY_JSON_PRETTY=1
        ;;
      --summary-by)
        shift
        [[ $# -gt 0 ]] || usage
        AUDIT_SUMMARY_BY="$1"
        ;;
      --summary-sort)
        shift
        [[ $# -gt 0 ]] || usage
        AUDIT_SUMMARY_SORT="$1"
        ;;
      --summary-top)
        shift
        [[ $# -gt 0 ]] || usage
        AUDIT_SUMMARY_TOP="$1"
        ;;
      --summary-min-entries)
        shift
        [[ $# -gt 0 ]] || usage
        AUDIT_SUMMARY_MIN_ENTRIES="$1"
        ;;
      --summary-max-entries)
        shift
        [[ $# -gt 0 ]] || usage
        AUDIT_SUMMARY_MAX_ENTRIES="$1"
        ;;
      --summary-min-messages)
        shift
        [[ $# -gt 0 ]] || usage
        AUDIT_SUMMARY_MIN_MESSAGES="$1"
        ;;
      --summary-max-messages)
        shift
        [[ $# -gt 0 ]] || usage
        AUDIT_SUMMARY_MAX_MESSAGES="$1"
        ;;
      --summary-include-latest)
        AUDIT_SUMMARY_INCLUDE_LATEST=1
        ;;
      --summary-include-oldest)
        AUDIT_SUMMARY_INCLUDE_OLDEST=1
        ;;
      --summary-include-span)
        AUDIT_SUMMARY_INCLUDE_SPAN=1
        ;;
      --summary-include-share)
        AUDIT_SUMMARY_INCLUDE_SHARE=1
        ;;
      --summary-no-header)
        AUDIT_SUMMARY_NO_HEADER=1
        ;;
      --summary-hide-footer)
        AUDIT_SUMMARY_HIDE_FOOTER=1
        ;;
      --summary-hide-group-counts)
        AUDIT_SUMMARY_HIDE_GROUP_COUNTS=1
        ;;
      --summary-hide-title)
        AUDIT_SUMMARY_HIDE_TITLE=1
        ;;
      --summary-hide-breaks)
        AUDIT_SUMMARY_HIDE_BREAKS=1
        ;;
      --summary-hide-indent)
        AUDIT_SUMMARY_HIDE_INDENT=1
        ;;
      --summary-separator)
        shift
        [[ $# -gt 0 ]] || usage
        AUDIT_SUMMARY_SEPARATOR="$1"
        ;;
      --summary-plain-values)
        AUDIT_SUMMARY_PLAIN_VALUES=1
        ;;
      --summary-value-delimiter)
        shift
        [[ $# -gt 0 ]] || usage
        AUDIT_SUMMARY_VALUE_DELIMITER="$1"
        ;;
      --summary-hide-global-latest)
        AUDIT_SUMMARY_HIDE_GLOBAL_LATEST=1
        ;;
      --csv)
        AUDIT_CSV=1
        ;;
      --count-only)
        AUDIT_COUNT_ONLY=1
        ;;
      --message-count-only)
        AUDIT_MESSAGE_COUNT_ONLY=1
        ;;
      --latest)
        AUDIT_LATEST=1
        ;;
      --oldest)
        AUDIT_OLDEST=1
        ;;
      --fail-if-found)
        AUDIT_FAIL_IF_FOUND=1
        ;;
      *)
        usage
        ;;
    esac
    shift
  done
}

default_seed_message() {
  python3 - <<'PY'
import json
import uuid

payload = {
    "eventType": "account.wallet.credit.requested.v1",
    "eventVersion": "v1",
    "occurredAt": "2026-03-11T23:59:00Z",
    "source": "dlq-replay-test",
    "payload": {
        "requestId": f"seed-{uuid.uuid4()}",
        "walletId": "acct-seed-1",
        "accountId": "acct-seed-1",
        "amount": 8.0,
        "currency": "HKD",
        "referenceId": "bet-seed-1",
        "reason": "DLQ_REPLAY_TEST",
        "requestedAt": "2026-03-11T23:59:00Z",
        "correlationId": "manual-corr-seed-1",
    },
    "correlationId": "manual-corr-seed-1",
    "producedAt": "2026-03-11T23:59:00Z",
    "partitionKey": "acct-seed-1",
    "metadata": {
        "seed": "true",
        "purpose": "dlq-replay-test",
    },
}
print(json.dumps(payload, separators=(",", ":")))
PY
}

default_seed_key() {
  printf 'acct-seed-1\n'
}

cmd_list() {
  local failures=0
  local topic
  local count

  show_connect_status
  printf '\n=== DLQ Topics ===\n'
  while IFS= read -r topic; do
    [[ -n "$topic" ]] || continue
    if topic_exists "$topic"; then
      count="$(topic_message_count "$topic")"
      if [[ "$count" -gt 0 ]]; then
        printf '[FAIL] %s has %s message(s)\n' "$topic" "$count"
        failures=1
      else
        printf '[PASS] %s is empty\n' "$topic"
      fi
    else
      if [[ "$STRICT_MODE" == "1" ]]; then
        printf '[FAIL] %s is missing\n' "$topic"
        failures=1
      else
        printf '[WARN] %s is missing\n' "$topic"
      fi
    fi
  done < <(list_dlq_topics)

  return "$failures"
}

cmd_sample() {
  local count
  local raw_file
  local filtered_file
  local filtered_count

  if ! topic_exists "$SOURCE_TOPIC"; then
    printf 'Topic not found: %s\n' "$SOURCE_TOPIC" >&2
    exit 1
  fi

  count="$(topic_message_count "$SOURCE_TOPIC")"
  raw_file="$(mktemp)"
  filtered_file="$(mktemp)"

  collect_messages "$SOURCE_TOPIC" "$MAX_MESSAGES" "$raw_file"
  apply_match_filter "$raw_file" "$filtered_file"
  filtered_count="$(file_message_count "$filtered_file")"

  printf 'Sampling %s (message count=%s, max=%s)\n' "$SOURCE_TOPIC" "$count" "$MAX_MESSAGES"
  if [[ -n "$MATCH_TEXT" ]]; then
    printf 'Filter: %s\n' "$MATCH_TEXT"
  fi
  printf 'Matched messages: %s\n\n' "$filtered_count"
  cat "$filtered_file"
  cleanup_temp_files "$raw_file" "$filtered_file"
}

cmd_replay() {
  local count
  local limit
  local raw_file
  local filtered_file
  local filtered_count
  local target_count_before

  if ! topic_exists "$SOURCE_TOPIC"; then
    printf 'Topic not found: %s\n' "$SOURCE_TOPIC" >&2
    exit 1
  fi

  resolve_target_topic "$SOURCE_TOPIC"
  count="$(topic_message_count "$SOURCE_TOPIC")"
  limit="$MAX_MESSAGES"
  if [[ "$MAX_MESSAGES" == "all" ]]; then
    limit="$count"
  fi

  raw_file="$(mktemp)"
  filtered_file="$(mktemp)"

  collect_messages "$SOURCE_TOPIC" "$limit" "$raw_file"
  apply_match_filter "$raw_file" "$filtered_file"
  filtered_count="$(file_message_count "$filtered_file")"

  printf 'Replay plan\n'
  printf '  source: %s\n' "$SOURCE_TOPIC"
  printf '  target: %s\n' "$TARGET_TOPIC"
  printf '  available messages: %s\n' "$count"
  printf '  replay limit: %s\n' "$limit"
  if [[ -n "$MATCH_TEXT" ]]; then
    printf '  match filter: %s\n' "$MATCH_TEXT"
  fi
  printf '  matched messages: %s\n' "$filtered_count"
  printf '  mode: %s\n' "$( [[ "$EXECUTE_MODE" == "1" ]] && printf 'execute' || printf 'dry-run' )"
  printf '  note: keys are preserved; headers are not preserved\n'

  if [[ "$count" -eq 0 ]]; then
    printf '[PASS] Source DLQ is empty; nothing to replay.\n'
    cleanup_temp_files "$raw_file" "$filtered_file"
    return 0
  fi

  if [[ "$limit" == "0" ]]; then
    printf '[PASS] Replay limit is 0; nothing to replay.\n'
    cleanup_temp_files "$raw_file" "$filtered_file"
    return 0
  fi

  if [[ "$filtered_count" == "0" ]]; then
    printf '[PASS] No messages matched the requested filter; nothing to replay.\n'
    cleanup_temp_files "$raw_file" "$filtered_file"
    return 0
  fi

  if [[ "$EXECUTE_MODE" != "1" ]]; then
    printf '\nDry-run sample from %s:\n\n' "$SOURCE_TOPIC"
    cat "$filtered_file"
    cleanup_temp_files "$raw_file" "$filtered_file"
    return 0
  fi

  target_count_before=0
  ensure_topic "$TARGET_TOPIC"
  target_count_before="$(topic_message_count "$TARGET_TOPIC")"
  produce_file_to_topic "$TARGET_TOPIC" "$filtered_file"
  wait_for_minimum_count "$TARGET_TOPIC" "$((target_count_before + filtered_count))"
  append_audit_entry "replay_execute" "$SOURCE_TOPIC" "$TARGET_TOPIC" "$filtered_count" "$MATCH_TEXT" ""
  printf '[PASS] Replayed %s message(s) from %s to %s\n' "$filtered_count" "$SOURCE_TOPIC" "$TARGET_TOPIC"
  cleanup_temp_files "$raw_file" "$filtered_file"
}

cmd_seed_test() {
  local seed_file
  local seed_count
  local topic_count_before
  local seed_payload
  local seed_key

  if [[ "$SOURCE_TOPIC" != *.dlq ]]; then
    printf 'seed-test expects a .dlq topic, got %s\n' "$SOURCE_TOPIC" >&2
    exit 1
  fi

  seed_file="$(mktemp)"
  if [[ -n "$SEED_MESSAGE" ]]; then
    seed_payload="$SEED_MESSAGE"
  else
    seed_payload="$(default_seed_message)"
  fi
  if [[ -n "$SEED_KEY" ]]; then
    seed_key="$SEED_KEY"
  else
    seed_key="$(default_seed_key)"
  fi
  printf '%s\t%s\n' "$seed_key" "$seed_payload" > "$seed_file"

  topic_count_before=0
  ensure_topic "$SOURCE_TOPIC"
  topic_count_before="$(topic_message_count "$SOURCE_TOPIC")"
  produce_file_to_topic "$SOURCE_TOPIC" "$seed_file"
  seed_count="$(file_message_count "$seed_file")"
  wait_for_minimum_count "$SOURCE_TOPIC" "$((topic_count_before + seed_count))"
  append_audit_entry "seed_test" "$SOURCE_TOPIC" "" "$seed_count" "" "$seed_key"
  printf '[PASS] Seeded %s message(s) into %s\n' "$seed_count" "$SOURCE_TOPIC"
  cleanup_temp_files "$seed_file"
}

cmd_purge_devtest() {
  if [[ "$SOURCE_TOPIC" != *".devtest."* ]]; then
    printf 'purge-devtest only supports topics containing .devtest., got %s\n' "$SOURCE_TOPIC" >&2
    exit 1
  fi

  if topic_exists "$SOURCE_TOPIC"; then
    docker compose exec -T kafka /opt/kafka/bin/kafka-topics.sh \
      --bootstrap-server "$BOOTSTRAP_SERVER" \
      --delete \
      --topic "$SOURCE_TOPIC" </dev/null >/dev/null
    wait_for_topic_absent "$SOURCE_TOPIC"
  fi

  ensure_topic "$SOURCE_TOPIC"
  append_audit_entry "purge_devtest" "$SOURCE_TOPIC" "$SOURCE_TOPIC" 0 "" ""
  printf '[PASS] Purged and recreated %s\n' "$SOURCE_TOPIC"
}

cmd_audit() {
  if [[ ! -f "$AUDIT_FILE" ]]; then
    printf '[PASS] Audit file not found: %s\n' "$AUDIT_FILE"
    return 0
  fi

  AUDIT_FILE="$AUDIT_FILE" \
  AUDIT_LIMIT="$AUDIT_LIMIT" \
  AUDIT_ACTION_FILTER="$AUDIT_ACTION_FILTER" \
  AUDIT_TOPIC_FILTER="$AUDIT_TOPIC_FILTER" \
  AUDIT_SOURCE_TOPIC_FILTER="$AUDIT_SOURCE_TOPIC_FILTER" \
  AUDIT_TARGET_TOPIC_FILTER="$AUDIT_TARGET_TOPIC_FILTER" \
  AUDIT_TARGET_MODE_FILTER="$AUDIT_TARGET_MODE_FILTER" \
  AUDIT_MATCH_TEXT_FILTER="$AUDIT_MATCH_TEXT_FILTER" \
  AUDIT_SEED_KEY_FILTER="$AUDIT_SEED_KEY_FILTER" \
  AUDIT_HAS_TARGET_TOPIC_FILTER="$AUDIT_HAS_TARGET_TOPIC_FILTER" \
  AUDIT_HAS_MATCH_TEXT_FILTER="$AUDIT_HAS_MATCH_TEXT_FILTER" \
  AUDIT_HAS_SEED_KEY_FILTER="$AUDIT_HAS_SEED_KEY_FILTER" \
  AUDIT_PRESERVES_KEYS_FILTER="$AUDIT_PRESERVES_KEYS_FILTER" \
  AUDIT_PRESERVES_HEADERS_FILTER="$AUDIT_PRESERVES_HEADERS_FILTER" \
  AUDIT_MESSAGE_COUNT_MIN="$AUDIT_MESSAGE_COUNT_MIN" \
  AUDIT_MESSAGE_COUNT_MAX="$AUDIT_MESSAGE_COUNT_MAX" \
  AUDIT_OPERATOR_FILTER="$AUDIT_OPERATOR_FILTER" \
  AUDIT_REVISION_FILTER="$AUDIT_REVISION_FILTER" \
  AUDIT_SUMMARY="$AUDIT_SUMMARY" \
  AUDIT_SUMMARY_JSON="$AUDIT_SUMMARY_JSON" \
  AUDIT_SUMMARY_JSONL="$AUDIT_SUMMARY_JSONL" \
  AUDIT_SUMMARY_JSON_PRETTY="$AUDIT_SUMMARY_JSON_PRETTY" \
  AUDIT_SUMMARY_BY="$AUDIT_SUMMARY_BY" \
  AUDIT_SUMMARY_SORT="$AUDIT_SUMMARY_SORT" \
  AUDIT_SUMMARY_TOP="$AUDIT_SUMMARY_TOP" \
  AUDIT_SUMMARY_MIN_ENTRIES="$AUDIT_SUMMARY_MIN_ENTRIES" \
  AUDIT_SUMMARY_MAX_ENTRIES="$AUDIT_SUMMARY_MAX_ENTRIES" \
  AUDIT_SUMMARY_MIN_MESSAGES="$AUDIT_SUMMARY_MIN_MESSAGES" \
  AUDIT_SUMMARY_MAX_MESSAGES="$AUDIT_SUMMARY_MAX_MESSAGES" \
  AUDIT_SUMMARY_INCLUDE_LATEST="$AUDIT_SUMMARY_INCLUDE_LATEST" \
  AUDIT_SUMMARY_INCLUDE_OLDEST="$AUDIT_SUMMARY_INCLUDE_OLDEST" \
  AUDIT_SUMMARY_INCLUDE_SPAN="$AUDIT_SUMMARY_INCLUDE_SPAN" \
  AUDIT_SUMMARY_INCLUDE_SHARE="$AUDIT_SUMMARY_INCLUDE_SHARE" \
  AUDIT_SUMMARY_NO_HEADER="$AUDIT_SUMMARY_NO_HEADER" \
  AUDIT_SUMMARY_HIDE_FOOTER="$AUDIT_SUMMARY_HIDE_FOOTER" \
  AUDIT_SUMMARY_HIDE_GROUP_COUNTS="$AUDIT_SUMMARY_HIDE_GROUP_COUNTS" \
  AUDIT_SUMMARY_HIDE_TITLE="$AUDIT_SUMMARY_HIDE_TITLE" \
  AUDIT_SUMMARY_HIDE_BREAKS="$AUDIT_SUMMARY_HIDE_BREAKS" \
  AUDIT_SUMMARY_HIDE_INDENT="$AUDIT_SUMMARY_HIDE_INDENT" \
  AUDIT_SUMMARY_SEPARATOR="$AUDIT_SUMMARY_SEPARATOR" \
  AUDIT_SUMMARY_PLAIN_VALUES="$AUDIT_SUMMARY_PLAIN_VALUES" \
  AUDIT_SUMMARY_VALUE_DELIMITER="$AUDIT_SUMMARY_VALUE_DELIMITER" \
  AUDIT_SUMMARY_HIDE_GLOBAL_LATEST="$AUDIT_SUMMARY_HIDE_GLOBAL_LATEST" \
  AUDIT_CSV="$AUDIT_CSV" \
  AUDIT_COUNT_ONLY="$AUDIT_COUNT_ONLY" \
  AUDIT_MESSAGE_COUNT_ONLY="$AUDIT_MESSAGE_COUNT_ONLY" \
  AUDIT_LATEST="$AUDIT_LATEST" \
  AUDIT_OLDEST="$AUDIT_OLDEST" \
  AUDIT_SINCE="$AUDIT_SINCE" \
  AUDIT_UNTIL="$AUDIT_UNTIL" \
  AUDIT_LAST_HOURS="$AUDIT_LAST_HOURS" \
  AUDIT_FAIL_IF_FOUND="$AUDIT_FAIL_IF_FOUND" \
  python3 - <<'PY'
from datetime import datetime, timedelta, timezone
from pathlib import Path
import json
import os
import sys

path = Path(os.environ["AUDIT_FILE"])
limit = int(os.environ["AUDIT_LIMIT"])
summary_json = os.environ["AUDIT_SUMMARY_JSON"] == "1"
summary_jsonl = os.environ["AUDIT_SUMMARY_JSONL"] == "1"
summary_json_pretty = os.environ["AUDIT_SUMMARY_JSON_PRETTY"] == "1"
action_filter = os.environ["AUDIT_ACTION_FILTER"]
topic_filter = os.environ["AUDIT_TOPIC_FILTER"]
source_topic_filter = os.environ["AUDIT_SOURCE_TOPIC_FILTER"]
target_topic_filter = os.environ["AUDIT_TARGET_TOPIC_FILTER"]
target_mode_filter = os.environ["AUDIT_TARGET_MODE_FILTER"]
match_text_filter = os.environ["AUDIT_MATCH_TEXT_FILTER"]
seed_key_filter = os.environ["AUDIT_SEED_KEY_FILTER"]
has_target_topic_filter = os.environ["AUDIT_HAS_TARGET_TOPIC_FILTER"]
has_match_text_filter = os.environ["AUDIT_HAS_MATCH_TEXT_FILTER"]
has_seed_key_filter = os.environ["AUDIT_HAS_SEED_KEY_FILTER"]
preserves_keys_filter = os.environ["AUDIT_PRESERVES_KEYS_FILTER"]
preserves_headers_filter = os.environ["AUDIT_PRESERVES_HEADERS_FILTER"]
message_count_min_filter = os.environ["AUDIT_MESSAGE_COUNT_MIN"]
message_count_max_filter = os.environ["AUDIT_MESSAGE_COUNT_MAX"]
operator_filter = os.environ["AUDIT_OPERATOR_FILTER"]
revision_filter = os.environ["AUDIT_REVISION_FILTER"]
since_filter = os.environ["AUDIT_SINCE"]
until_filter = os.environ["AUDIT_UNTIL"]
last_hours_filter = os.environ["AUDIT_LAST_HOURS"]
summary_by = os.environ["AUDIT_SUMMARY_BY"] or "default"
summary_sort = os.environ["AUDIT_SUMMARY_SORT"] or "key"
summary_top_raw = os.environ["AUDIT_SUMMARY_TOP"]
summary_min_entries_raw = os.environ["AUDIT_SUMMARY_MIN_ENTRIES"]
summary_max_entries_raw = os.environ["AUDIT_SUMMARY_MAX_ENTRIES"]
summary_min_messages_raw = os.environ["AUDIT_SUMMARY_MIN_MESSAGES"]
summary_max_messages_raw = os.environ["AUDIT_SUMMARY_MAX_MESSAGES"]
summary_include_latest = os.environ["AUDIT_SUMMARY_INCLUDE_LATEST"] == "1"
summary_include_oldest = os.environ["AUDIT_SUMMARY_INCLUDE_OLDEST"] == "1"
summary_include_span = os.environ["AUDIT_SUMMARY_INCLUDE_SPAN"] == "1"
summary_include_share = os.environ["AUDIT_SUMMARY_INCLUDE_SHARE"] == "1"
summary_no_header = os.environ["AUDIT_SUMMARY_NO_HEADER"] == "1"
summary_hide_footer = os.environ["AUDIT_SUMMARY_HIDE_FOOTER"] == "1"
summary_hide_group_counts = os.environ["AUDIT_SUMMARY_HIDE_GROUP_COUNTS"] == "1"
summary_hide_title = os.environ["AUDIT_SUMMARY_HIDE_TITLE"] == "1"
summary_hide_breaks = os.environ["AUDIT_SUMMARY_HIDE_BREAKS"] == "1"
summary_hide_indent = os.environ["AUDIT_SUMMARY_HIDE_INDENT"] == "1"
summary_separator = os.environ["AUDIT_SUMMARY_SEPARATOR"]
summary_plain_values = os.environ["AUDIT_SUMMARY_PLAIN_VALUES"] == "1"
summary_value_delimiter = os.environ["AUDIT_SUMMARY_VALUE_DELIMITER"] or ":"
summary_hide_global_latest = os.environ["AUDIT_SUMMARY_HIDE_GLOBAL_LATEST"] == "1"
if summary_no_header and os.environ["AUDIT_SUMMARY_HIDE_GLOBAL_LATEST"] != "1":
    summary_hide_global_latest = True

allowed_summary_by = {"default", "action", "topic", "operator", "target-mode", "repo-revision"}
if summary_by not in allowed_summary_by:
    print(
        "Invalid --summary-by value: "
        f"{summary_by}. Expected one of action, topic, operator, target-mode, repo-revision.",
        file=sys.stderr,
    )
    sys.exit(1)
allowed_summary_sort = {"key", "entries", "messages"}
if summary_sort not in allowed_summary_sort:
    print(
        "Invalid --summary-sort value: "
        f"{summary_sort}. Expected one of key, entries, messages.",
        file=sys.stderr,
    )
    sys.exit(1)

def parse_timestamp(value: str | None, label: str):
    if not value:
        return None
    normalized = value.replace("Z", "+00:00")
    try:
        parsed = datetime.fromisoformat(normalized)
    except ValueError:
        print(f"Invalid {label} timestamp: {value}", file=sys.stderr)
        sys.exit(1)
    if parsed.tzinfo is None:
        parsed = parsed.replace(tzinfo=timezone.utc)
    return parsed

def parse_boolean_filter(raw: str, label: str):
    if not raw:
        return None
    normalized = raw.strip().lower()
    if normalized == "true":
        return True
    if normalized == "false":
        return False
    print(f"Invalid {label} value: {raw}", file=sys.stderr)
    sys.exit(1)

def parse_non_negative_int(raw: str, label: str):
    if not raw:
        return None
    try:
        parsed = int(raw)
    except ValueError:
        print(f"Invalid {label} value: {raw}", file=sys.stderr)
        sys.exit(1)
    if parsed < 0:
        print(f"Invalid {label} value: {raw}", file=sys.stderr)
        sys.exit(1)
    return parsed

since_dt = parse_timestamp(since_filter, "--since")
until_dt = parse_timestamp(until_filter, "--until")
preserves_keys_expected = parse_boolean_filter(preserves_keys_filter, "--preserves-keys")
preserves_headers_expected = parse_boolean_filter(preserves_headers_filter, "--preserves-headers")
has_target_topic_expected = parse_boolean_filter(has_target_topic_filter, "--has-target-topic")
has_match_text_expected = parse_boolean_filter(has_match_text_filter, "--has-match-text")
has_seed_key_expected = parse_boolean_filter(has_seed_key_filter, "--has-seed-key")
summary_top = parse_non_negative_int(summary_top_raw, "--summary-top")
if summary_top == 0:
    print("Invalid --summary-top value: 0", file=sys.stderr)
    sys.exit(1)
summary_min_entries = parse_non_negative_int(summary_min_entries_raw, "--summary-min-entries")
summary_max_entries = parse_non_negative_int(summary_max_entries_raw, "--summary-max-entries")
if summary_min_entries is not None and summary_max_entries is not None and summary_min_entries > summary_max_entries:
    print("Cannot use --summary-min-entries greater than --summary-max-entries.", file=sys.stderr)
    sys.exit(1)
summary_min_messages = parse_non_negative_int(summary_min_messages_raw, "--summary-min-messages")
summary_max_messages = parse_non_negative_int(summary_max_messages_raw, "--summary-max-messages")
if summary_min_messages is not None and summary_max_messages is not None and summary_min_messages > summary_max_messages:
    print("Cannot use --summary-min-messages greater than --summary-max-messages.", file=sys.stderr)
    sys.exit(1)
message_count_min = parse_non_negative_int(message_count_min_filter, "--message-count-min")
message_count_max = parse_non_negative_int(message_count_max_filter, "--message-count-max")
if message_count_min is not None and message_count_max is not None and message_count_min > message_count_max:
    print("Cannot use --message-count-min greater than --message-count-max.", file=sys.stderr)
    sys.exit(1)
if last_hours_filter:
    try:
        last_hours = float(last_hours_filter)
    except ValueError:
        print(f"Invalid --last-hours value: {last_hours_filter}", file=sys.stderr)
        sys.exit(1)
    if last_hours < 0:
        print(f"Invalid --last-hours value: {last_hours_filter}", file=sys.stderr)
        sys.exit(1)
    if since_dt is not None or until_dt is not None:
        print("Cannot combine --last-hours with --since or --until.", file=sys.stderr)
        sys.exit(1)
    until_dt = datetime.now(timezone.utc)
    since_dt = until_dt - timedelta(hours=last_hours)

entries = []
with path.open("r", encoding="utf-8", errors="ignore") as handle:
    for line in handle:
        line = line.strip()
        if not line:
            continue
        try:
            entry = json.loads(line)
        except json.JSONDecodeError:
            continue
        if action_filter and entry.get("action") != action_filter:
            continue
        if topic_filter:
            source = entry.get("sourceTopic") or ""
            target = entry.get("targetTopic") or ""
            if topic_filter not in source and topic_filter not in target:
                continue
        if source_topic_filter and entry.get("sourceTopic") != source_topic_filter:
            continue
        if target_topic_filter and entry.get("targetTopic") != target_topic_filter:
            continue
        if target_mode_filter and entry.get("targetMode") != target_mode_filter:
            continue
        if match_text_filter and entry.get("matchText") != match_text_filter:
            continue
        if seed_key_filter and entry.get("seedKey") != seed_key_filter:
            continue
        if has_target_topic_expected is not None and bool(entry.get("targetTopic")) != has_target_topic_expected:
            continue
        if has_match_text_expected is not None and bool(entry.get("matchText")) != has_match_text_expected:
            continue
        if has_seed_key_expected is not None and bool(entry.get("seedKey")) != has_seed_key_expected:
            continue
        if preserves_keys_expected is not None and entry.get("preservesKeys") != preserves_keys_expected:
            continue
        if preserves_headers_expected is not None and entry.get("preservesHeaders") != preserves_headers_expected:
            continue
        entry_message_count = int(entry.get("messageCount") or 0)
        if message_count_min is not None and entry_message_count < message_count_min:
            continue
        if message_count_max is not None and entry_message_count > message_count_max:
            continue
        if operator_filter and entry.get("operator") != operator_filter:
            continue
        if revision_filter and entry.get("repoRevision") != revision_filter:
            continue
        recorded_at_raw = entry.get("recordedAt") or ""
        recorded_at_dt = parse_timestamp(recorded_at_raw, "entry recordedAt")
        if since_dt and (recorded_at_dt is None or recorded_at_dt < since_dt):
            continue
        if until_dt and (recorded_at_dt is None or recorded_at_dt > until_dt):
            continue
        entries.append(entry)

if limit >= 0:
    entries = entries[-limit:]

if os.environ.get("AUDIT_LATEST") == "1" and os.environ.get("AUDIT_OLDEST") == "1":
    print("Cannot combine --latest with --oldest.", file=sys.stderr)
    sys.exit(1)
if (os.environ.get("AUDIT_LATEST") == "1" or os.environ.get("AUDIT_OLDEST") == "1") and (
    os.environ.get("AUDIT_SUMMARY") == "1"
    or os.environ.get("AUDIT_CSV") == "1"
    or os.environ.get("AUDIT_COUNT_ONLY") == "1"
    or os.environ.get("AUDIT_MESSAGE_COUNT_ONLY") == "1"
):
    print("Cannot combine latest/oldest modes with summary or count-only modes.", file=sys.stderr)
    sys.exit(1)
if os.environ.get("AUDIT_LATEST") == "1" and entries:
    entries = [max(entries, key=lambda entry: entry.get("recordedAt") or "")]
if os.environ.get("AUDIT_OLDEST") == "1" and entries:
    entries = [min(entries, key=lambda entry: entry.get("recordedAt") or "")]

if os.environ.get("AUDIT_SUMMARY") == "1" and os.environ.get("AUDIT_CSV") == "1":
    print("Cannot use --summary and --csv together.", file=sys.stderr)
    sys.exit(1)
if summary_json and os.environ.get("AUDIT_CSV") == "1":
    print("Cannot use --summary-json with --csv.", file=sys.stderr)
    sys.exit(1)
if summary_jsonl and os.environ.get("AUDIT_CSV") == "1":
    print("Cannot use --summary-jsonl with --csv.", file=sys.stderr)
    sys.exit(1)
if summary_json and summary_jsonl:
    print("Cannot use --summary-json with --summary-jsonl.", file=sys.stderr)
    sys.exit(1)
if summary_json_pretty and not (summary_json or summary_jsonl):
    print("Cannot use --summary-json-pretty without --summary-json or --summary-jsonl.", file=sys.stderr)
    sys.exit(1)
if os.environ.get("AUDIT_COUNT_ONLY") == "1" and os.environ.get("AUDIT_MESSAGE_COUNT_ONLY") == "1":
    print("Cannot use --count-only with --message-count-only.", file=sys.stderr)
    sys.exit(1)
if (os.environ.get("AUDIT_COUNT_ONLY") == "1" or os.environ.get("AUDIT_MESSAGE_COUNT_ONLY") == "1") and (
    os.environ.get("AUDIT_SUMMARY") == "1" or os.environ.get("AUDIT_CSV") == "1"
):
    print("Cannot use count-only modes with --summary or --csv.", file=sys.stderr)
    sys.exit(1)
if os.environ.get("AUDIT_COUNT_ONLY") == "1":
    print(len(entries))
elif os.environ.get("AUDIT_MESSAGE_COUNT_ONLY") == "1":
    print(sum(int(entry.get("messageCount") or 0) for entry in entries))
else:
    if not ((os.environ.get("AUDIT_SUMMARY") == "1" and summary_no_header) or summary_json or summary_jsonl):
        print(f"Audit file: {path}")
        print(f"Entries shown: {len(entries)}")
        if action_filter:
            print(f"Action filter: {action_filter}")
        if topic_filter:
            print(f"Topic filter: {topic_filter}")
        if source_topic_filter:
            print(f"Source-topic filter: {source_topic_filter}")
        if target_topic_filter:
            print(f"Target-topic filter: {target_topic_filter}")
        if target_mode_filter:
            print(f"Target-mode filter: {target_mode_filter}")
        if match_text_filter:
            print(f"Match-text filter: {match_text_filter}")
        if seed_key_filter:
            print(f"Seed-key filter: {seed_key_filter}")
        if has_target_topic_filter:
            print(f"Has-target-topic filter: {has_target_topic_filter}")
        if has_match_text_filter:
            print(f"Has-match-text filter: {has_match_text_filter}")
        if has_seed_key_filter:
            print(f"Has-seed-key filter: {has_seed_key_filter}")
        if preserves_keys_filter:
            print(f"Preserves-keys filter: {preserves_keys_filter}")
        if preserves_headers_filter:
            print(f"Preserves-headers filter: {preserves_headers_filter}")
        if message_count_min_filter:
            print(f"Message-count-min filter: {message_count_min_filter}")
        if message_count_max_filter:
            print(f"Message-count-max filter: {message_count_max_filter}")
        if operator_filter:
            print(f"Operator filter: {operator_filter}")
        if revision_filter:
            print(f"Repo-revision filter: {revision_filter}")
        if since_filter:
            print(f"Since filter: {since_filter}")
        if until_filter:
            print(f"Until filter: {until_filter}")
        if last_hours_filter:
            print(f"Last-hours filter: {last_hours_filter}")
        if os.environ.get("AUDIT_SUMMARY") == "1" and summary_by != "default":
            print(f"Summary-by: {summary_by}")
        if os.environ.get("AUDIT_SUMMARY") == "1" and summary_sort != "key":
            print(f"Summary-sort: {summary_sort}")
        if os.environ.get("AUDIT_SUMMARY") == "1" and summary_top_raw:
            print(f"Summary-top: {summary_top_raw}")
        if os.environ.get("AUDIT_SUMMARY") == "1" and summary_min_entries_raw:
            print(f"Summary-min-entries: {summary_min_entries_raw}")
        if os.environ.get("AUDIT_SUMMARY") == "1" and summary_max_entries_raw:
            print(f"Summary-max-entries: {summary_max_entries_raw}")
        if os.environ.get("AUDIT_SUMMARY") == "1" and summary_min_messages_raw:
            print(f"Summary-min-messages: {summary_min_messages_raw}")
        if os.environ.get("AUDIT_SUMMARY") == "1" and summary_max_messages_raw:
            print(f"Summary-max-messages: {summary_max_messages_raw}")
        if os.environ.get("AUDIT_SUMMARY") == "1" and summary_include_latest:
            print("Summary-include-latest: true")
        if os.environ.get("AUDIT_SUMMARY") == "1" and summary_include_oldest:
            print("Summary-include-oldest: true")
        if os.environ.get("AUDIT_SUMMARY") == "1" and summary_include_span:
            print("Summary-include-span: true")
        if os.environ.get("AUDIT_SUMMARY") == "1" and summary_include_share:
            print("Summary-include-share: true")
        if os.environ.get("AUDIT_SUMMARY") == "1" and summary_no_header:
            print("Summary-no-header: true")
        if os.environ.get("AUDIT_SUMMARY") == "1" and summary_hide_footer:
            print("Summary-hide-footer: true")
        if os.environ.get("AUDIT_SUMMARY") == "1" and summary_hide_group_counts:
            print("Summary-hide-group-counts: true")
        if os.environ.get("AUDIT_SUMMARY") == "1" and summary_hide_title:
            print("Summary-hide-title: true")
        if os.environ.get("AUDIT_SUMMARY") == "1" and summary_hide_breaks:
            print("Summary-hide-breaks: true")
        if os.environ.get("AUDIT_SUMMARY") == "1" and summary_hide_indent:
            print("Summary-hide-indent: true")
        if os.environ.get("AUDIT_SUMMARY") == "1" and summary_separator:
            print(f"Summary-separator: {summary_separator}")
        if os.environ.get("AUDIT_SUMMARY") == "1" and summary_plain_values:
            print("Summary-plain-values: true")
        if os.environ.get("AUDIT_SUMMARY") == "1" and os.environ["AUDIT_SUMMARY_VALUE_DELIMITER"]:
            print(f"Summary-value-delimiter: {os.environ['AUDIT_SUMMARY_VALUE_DELIMITER']}")
        if os.environ.get("AUDIT_SUMMARY") == "1" and os.environ["AUDIT_SUMMARY_HIDE_GLOBAL_LATEST"] == "1":
            print("Summary-hide-global-latest: true")
        print("")
if os.environ.get("AUDIT_COUNT_ONLY") == "1" or os.environ.get("AUDIT_MESSAGE_COUNT_ONLY") == "1":
    pass
elif os.environ.get("AUDIT_SUMMARY") == "1":
    group_counts = {}
    latest = None

    total_entries = len(entries)
    total_messages = sum(int(entry.get("messageCount") or 0) for entry in entries)

    def summary_suffix(stats):
        latest_value = stats.get("latest") or "n/a"
        oldest_value = stats.get("oldest") or "n/a"
        parts = []
        if summary_include_latest:
            parts.append(f"latest={latest_value}")
        if summary_include_oldest:
            parts.append(f"oldest={oldest_value}")
        if summary_include_span:
            parts.append(f"span={oldest_value}..{latest_value}")
        if summary_include_share:
            entry_share = 0.0 if total_entries == 0 else (stats["entries"] / total_entries) * 100.0
            message_share = 0.0 if total_messages == 0 else (stats["messages"] / total_messages) * 100.0
            parts.append(f"entry-share={entry_share:.1f}%")
            parts.append(f"message-share={message_share:.1f}%")
        return f" {' '.join(parts)}" if parts else ""

    row_prefix = "" if summary_hide_indent else "  "

    def format_row(label, stats):
        suffix = summary_suffix(stats)
        separator = summary_separator if summary_separator else ""
        if summary_plain_values:
            return f"{row_prefix}{label}{summary_value_delimiter}{stats['entries']}{summary_value_delimiter}{stats['messages']}{suffix}{separator}"
        return f"{row_prefix}{label}: entries={stats['entries']} messages={stats['messages']}{suffix}{separator}"

    for entry in entries:
        message_count = int(entry.get("messageCount") or 0)
        if summary_by == "default":
            group_key = f"action:{entry.get('action') or 'unknown'}"
        elif summary_by == "action":
            group_key = entry.get("action") or "unknown"
        elif summary_by == "topic":
            group_key = entry.get("sourceTopic") or entry.get("targetTopic") or "unknown"
        elif summary_by == "operator":
            group_key = entry.get("operator") or "unknown"
        elif summary_by == "target-mode":
            group_key = entry.get("targetMode") or "unknown"
        else:
            group_key = entry.get("repoRevision") or "unknown"
        stats = group_counts.setdefault(group_key, {"entries": 0, "messages": 0, "latest": None, "oldest": None})
        stats["entries"] += 1
        stats["messages"] += message_count
        entry_latest = entry.get("recordedAt")
        if entry_latest and (stats["latest"] is None or entry_latest > stats["latest"]):
            stats["latest"] = entry_latest
        if entry_latest and (stats["oldest"] is None or entry_latest < stats["oldest"]):
            stats["oldest"] = entry_latest
        recorded_at = entry.get("recordedAt")
        if recorded_at and (latest is None or recorded_at > latest):
            latest = recorded_at

    def ordered_group_items(mapping):
        original_total_groups = len(mapping)
        items = list(mapping.items())
        if summary_min_entries is not None:
            items = [item for item in items if item[1]["entries"] >= summary_min_entries]
        if summary_max_entries is not None:
            items = [item for item in items if item[1]["entries"] <= summary_max_entries]
        if summary_min_messages is not None:
            items = [item for item in items if item[1]["messages"] >= summary_min_messages]
        if summary_max_messages is not None:
            items = [item for item in items if item[1]["messages"] <= summary_max_messages]
        eligible_groups = len(items)
        filtered_out_groups = original_total_groups - eligible_groups
        if summary_sort == "key":
            items.sort(key=lambda item: item[0])
        elif summary_sort == "entries":
            items.sort(key=lambda item: (-item[1]["entries"], item[0]))
        else:
            items.sort(key=lambda item: (-item[1]["messages"], item[0]))
        if summary_top is not None:
            items = items[:summary_top]
        truncated_groups = eligible_groups - len(items)
        return items, eligible_groups, original_total_groups, filtered_out_groups, truncated_groups

    def summary_row_dict(label, stats):
        row = {
            "key": label,
            "entries": stats["entries"],
            "messages": stats["messages"],
        }
        if summary_include_latest:
            row["latest"] = stats.get("latest") or "n/a"
        if summary_include_oldest:
            row["oldest"] = stats.get("oldest") or "n/a"
        if summary_include_span:
            row["span"] = f"{stats.get('oldest') or 'n/a'}..{stats.get('latest') or 'n/a'}"
        if summary_include_share:
            row["entrySharePct"] = round(0.0 if total_entries == 0 else (stats["entries"] / total_entries) * 100.0, 1)
            row["messageSharePct"] = round(0.0 if total_messages == 0 else (stats["messages"] / total_messages) * 100.0, 1)
        return row

    def emit_json(value):
        if summary_json_pretty:
            print(json.dumps(value, indent=2, sort_keys=True))
        else:
            print(json.dumps(value, separators=(",", ":")))

    if summary_json or summary_jsonl:
        payload = {
            "summaryBy": summary_by,
            "summarySort": summary_sort,
            "entriesShown": len(entries),
            "latestEntry": latest or "n/a",
        }
        if summary_top is not None:
            payload["summaryTop"] = summary_top
        if summary_min_entries is not None:
            payload["summaryMinEntries"] = summary_min_entries
        if summary_max_entries is not None:
            payload["summaryMaxEntries"] = summary_max_entries
        if summary_min_messages is not None:
            payload["summaryMinMessages"] = summary_min_messages
        if summary_max_messages is not None:
            payload["summaryMaxMessages"] = summary_max_messages
        if summary_by == "default":
            action_counts = {}
            topic_counts = {}
            for entry in entries:
                action = entry.get("action") or "unknown"
                message_count = int(entry.get("messageCount") or 0)
                recorded_at = entry.get("recordedAt")
                action_stats = action_counts.setdefault(action, {"entries": 0, "messages": 0, "latest": None, "oldest": None})
                action_stats["entries"] += 1
                action_stats["messages"] += message_count
                if recorded_at and (action_stats["latest"] is None or recorded_at > action_stats["latest"]):
                    action_stats["latest"] = recorded_at
                if recorded_at and (action_stats["oldest"] is None or recorded_at < action_stats["oldest"]):
                    action_stats["oldest"] = recorded_at
                topic = entry.get("sourceTopic") or entry.get("targetTopic") or "unknown"
                topic_stats = topic_counts.setdefault(topic, {"entries": 0, "messages": 0, "latest": None, "oldest": None})
                topic_stats["entries"] += 1
                topic_stats["messages"] += message_count
                if recorded_at and (topic_stats["latest"] is None or recorded_at > topic_stats["latest"]):
                    topic_stats["latest"] = recorded_at
                if recorded_at and (topic_stats["oldest"] is None or recorded_at < topic_stats["oldest"]):
                    topic_stats["oldest"] = recorded_at
            ordered_actions, eligible_action_groups, total_action_groups, filtered_action_groups, omitted_action_groups = ordered_group_items(action_counts)
            ordered_topics, eligible_topic_groups, total_topic_groups, filtered_topic_groups, omitted_topic_groups = ordered_group_items(topic_counts)
            payload["sections"] = {
                "actions": {
                    "shownGroups": len(ordered_actions),
                    "eligibleGroups": eligible_action_groups,
                    "totalGroups": total_action_groups,
                    "filteredOutGroups": filtered_action_groups,
                    "omittedGroups": omitted_action_groups,
                    "rows": [summary_row_dict(label, stats) for label, stats in ordered_actions],
                },
                "topics": {
                    "shownGroups": len(ordered_topics),
                    "eligibleGroups": eligible_topic_groups,
                    "totalGroups": total_topic_groups,
                    "filteredOutGroups": filtered_topic_groups,
                    "omittedGroups": omitted_topic_groups,
                    "rows": [summary_row_dict(label, stats) for label, stats in ordered_topics],
                },
            }
        else:
            ordered_groups, eligible_group_count, total_group_count, filtered_group_count, omitted_group_count = ordered_group_items(group_counts)
            payload["groups"] = {
                "shownGroups": len(ordered_groups),
                "eligibleGroups": eligible_group_count,
                "totalGroups": total_group_count,
                "filteredOutGroups": filtered_group_count,
                "omittedGroups": omitted_group_count,
                "rows": [summary_row_dict(label, stats) for label, stats in ordered_groups],
            }
        if summary_jsonl:
            metadata = {
                "type": "summaryMeta",
                "summaryBy": payload["summaryBy"],
                "summarySort": payload["summarySort"],
                "entriesShown": payload["entriesShown"],
                "latestEntry": payload["latestEntry"],
            }
            for key in ("summaryTop", "summaryMinEntries", "summaryMaxEntries", "summaryMinMessages", "summaryMaxMessages"):
                if key in payload:
                    metadata[key] = payload[key]
            emit_json(metadata)
            if summary_by == "default":
                for section_name in ("actions", "topics"):
                    section = payload["sections"][section_name]
                    for row in section["rows"]:
                        emit_json({
                            "type": "summaryRow",
                            "section": section_name,
                            "summaryBy": section_name[:-1],
                            "shownGroups": section["shownGroups"],
                            "eligibleGroups": section["eligibleGroups"],
                            "totalGroups": section["totalGroups"],
                            "filteredOutGroups": section["filteredOutGroups"],
                            "omittedGroups": section["omittedGroups"],
                            **row,
                        })
            else:
                section = payload["groups"]
                for row in section["rows"]:
                    emit_json({
                        "type": "summaryRow",
                        "section": "groups",
                        "summaryBy": payload["summaryBy"],
                        "shownGroups": section["shownGroups"],
                        "eligibleGroups": section["eligibleGroups"],
                        "totalGroups": section["totalGroups"],
                        "filteredOutGroups": section["filteredOutGroups"],
                        "omittedGroups": section["omittedGroups"],
                        **row,
                    })
        else:
            emit_json(payload)
        sys.exit(0)

    if summary_by == "default":
        action_counts = {}
        topic_counts = {}
        for entry in entries:
            action = entry.get("action") or "unknown"
            message_count = int(entry.get("messageCount") or 0)
            recorded_at = entry.get("recordedAt")
            action_stats = action_counts.setdefault(action, {"entries": 0, "messages": 0, "latest": None, "oldest": None})
            action_stats["entries"] += 1
            action_stats["messages"] += message_count
            if recorded_at and (action_stats["latest"] is None or recorded_at > action_stats["latest"]):
                action_stats["latest"] = recorded_at
            if recorded_at and (action_stats["oldest"] is None or recorded_at < action_stats["oldest"]):
                action_stats["oldest"] = recorded_at
            topic = entry.get("sourceTopic") or entry.get("targetTopic") or "unknown"
            topic_stats = topic_counts.setdefault(topic, {"entries": 0, "messages": 0, "latest": None, "oldest": None})
            topic_stats["entries"] += 1
            topic_stats["messages"] += message_count
            if recorded_at and (topic_stats["latest"] is None or recorded_at > topic_stats["latest"]):
                topic_stats["latest"] = recorded_at
            if recorded_at and (topic_stats["oldest"] is None or recorded_at < topic_stats["oldest"]):
                topic_stats["oldest"] = recorded_at

        if not summary_hide_title:
            print("Action counts:")
        ordered_actions, eligible_action_groups, total_action_groups, filtered_action_groups, omitted_action_groups = ordered_group_items(action_counts)
        if not summary_hide_group_counts:
            print(f"{row_prefix}groups shown: {len(ordered_actions)} of {eligible_action_groups} eligible ({total_action_groups} total)")
        for action, stats in ordered_actions:
            print(format_row(action, stats))
        if filtered_action_groups > 0:
            print(f"{row_prefix}... {filtered_action_groups} action group(s) filtered out by summary thresholds")
        if omitted_action_groups > 0:
            print(f"{row_prefix}... {omitted_action_groups} more action group(s) omitted")
        if not summary_hide_breaks:
            print("")
        if not summary_hide_title:
            print("Topic counts:")
        ordered_topics, eligible_topic_groups, total_topic_groups, filtered_topic_groups, omitted_topic_groups = ordered_group_items(topic_counts)
        if not summary_hide_group_counts:
            print(f"{row_prefix}groups shown: {len(ordered_topics)} of {eligible_topic_groups} eligible ({total_topic_groups} total)")
        for topic, stats in ordered_topics:
            print(format_row(topic, stats))
        if filtered_topic_groups > 0:
            print(f"{row_prefix}... {filtered_topic_groups} topic group(s) filtered out by summary thresholds")
        if omitted_topic_groups > 0:
            print(f"{row_prefix}... {omitted_topic_groups} more topic group(s) omitted")
        if summary_no_header and not summary_hide_footer:
            if not summary_hide_breaks:
                print("")
            print(f"Summary groups total: actions={eligible_action_groups} eligible/{total_action_groups} total topics={eligible_topic_groups} eligible/{total_topic_groups} total")
    else:
        ordered_groups, eligible_group_count, total_group_count, filtered_group_count, omitted_group_count = ordered_group_items(group_counts)
        if not summary_hide_title:
            print(f"Summary counts by {summary_by}:")
        if not summary_hide_group_counts:
            print(f"{row_prefix}groups shown: {len(ordered_groups)} of {eligible_group_count} eligible ({total_group_count} total)")
        for key, stats in ordered_groups:
            print(format_row(key, stats))
        if filtered_group_count > 0:
            print(f"{row_prefix}... {filtered_group_count} {summary_by} group(s) filtered out by summary thresholds")
        if omitted_group_count > 0:
            print(f"{row_prefix}... {omitted_group_count} more {summary_by} group(s) omitted")
        if summary_no_header and not summary_hide_footer:
            if not summary_hide_breaks:
                print("")
            print(f"Summary groups total: {summary_by}={eligible_group_count} eligible/{total_group_count} total")
    if not summary_hide_breaks:
        print("")
    if not summary_hide_global_latest:
        print(f"Latest entry: {latest or 'n/a'}")
elif os.environ.get("AUDIT_CSV") == "1":
    columns = [
        "recordedAt",
        "action",
        "sourceTopic",
        "targetTopic",
        "targetMode",
        "messageCount",
        "matchText",
        "seedKey",
        "repoRevision",
        "operator",
    ]
    print(",".join(columns))
    for entry in entries:
        values = []
        for column in columns:
            value = entry.get(column)
            text = "" if value is None else str(value)
            text = text.replace('"', '""')
            values.append(f'"{text}"')
        print(",".join(values))
else:
    for entry in entries:
        print(json.dumps(entry, separators=(",", ":")))

if os.environ.get("AUDIT_FAIL_IF_FOUND") == "1" and entries:
    sys.exit(1)
PY
}

require_kafka_runtime() {
  require_cmd docker
  require_cmd python3

  if ! compose_running kafka; then
    printf 'Kafka is not running; start the compose stack first.\n' >&2
    exit 1
  fi
}

main() {
  require_cmd python3

  case "$COMMAND" in
    list)
      require_kafka_runtime
      parse_list_args "$@"
      cmd_list
      ;;
    sample)
      require_kafka_runtime
      parse_sample_args "$@"
      cmd_sample
      ;;
    replay)
      require_kafka_runtime
      parse_replay_args "$@"
      cmd_replay
      ;;
    seed-test)
      require_kafka_runtime
      parse_seed_args "$@"
      cmd_seed_test
      ;;
    purge-devtest)
      require_kafka_runtime
      parse_purge_args "$@"
      cmd_purge_devtest
      ;;
    audit)
      parse_audit_args "$@"
      cmd_audit
      ;;
    *)
      usage
      ;;
  esac
}

main "$@"
