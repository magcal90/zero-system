#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

BOOTSTRAP_SERVER="${BOOTSTRAP_SERVER:-kafka:9092}"
CONNECT_URL="${CONNECT_URL:-http://localhost:18083}"
MAX_MESSAGES="${MAX_MESSAGES:-10}"

COMMAND="${1:-}"
shift || true

INT001_MODE=0
STRICT_MODE=0
EXECUTE_MODE=0
SOURCE_TOPIC=""
TARGET_MODE="quarantine"
TARGET_TOPIC=""

usage() {
  cat <<'EOF' >&2
Usage:
  scripts/dlq_replay.sh list [--int001] [--strict]
  scripts/dlq_replay.sh sample <dlq-topic> [--max-messages N]
  scripts/dlq_replay.sh replay <dlq-topic> [--to quarantine|original|<topic>] [--max-messages N] [--execute]

Notes:
  - Replay is dry-run by default; pass --execute to actually produce messages.
  - Quarantine target defaults to <dlq-topic>.quarantine.
  - Original target strips the trailing .dlq suffix.
  - This local tool replays message values only; keys and headers are not preserved.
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
  docker compose ps --status running "$1" >/dev/null 2>&1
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

topic_message_count() {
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
}

consume_topic() {
  local topic="$1"
  local max_messages="$2"
  docker compose exec -T kafka /opt/kafka/bin/kafka-console-consumer.sh \
    --bootstrap-server "$BOOTSTRAP_SERVER" \
    --topic "$topic" \
    --from-beginning \
    --timeout-ms 2000 \
    --max-messages "$max_messages" </dev/null 2>/dev/null || true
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

  if ! topic_exists "$SOURCE_TOPIC"; then
    printf 'Topic not found: %s\n' "$SOURCE_TOPIC" >&2
    exit 1
  fi

  count="$(topic_message_count "$SOURCE_TOPIC")"
  printf 'Sampling %s (message count=%s, max=%s)\n\n' "$SOURCE_TOPIC" "$count" "$MAX_MESSAGES"
  consume_topic "$SOURCE_TOPIC" "$MAX_MESSAGES"
}

cmd_replay() {
  local count
  local limit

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

  printf 'Replay plan\n'
  printf '  source: %s\n' "$SOURCE_TOPIC"
  printf '  target: %s\n' "$TARGET_TOPIC"
  printf '  available messages: %s\n' "$count"
  printf '  replay limit: %s\n' "$limit"
  printf '  mode: %s\n' "$( [[ "$EXECUTE_MODE" == "1" ]] && printf 'execute' || printf 'dry-run' )"
  printf '  note: values only; keys and headers are not preserved\n'

  if [[ "$count" -eq 0 ]]; then
    printf '[PASS] Source DLQ is empty; nothing to replay.\n'
    return 0
  fi

  if [[ "$limit" == "0" ]]; then
    printf '[PASS] Replay limit is 0; nothing to replay.\n'
    return 0
  fi

  if [[ "$EXECUTE_MODE" != "1" ]]; then
    printf '\nDry-run sample from %s:\n\n' "$SOURCE_TOPIC"
    consume_topic "$SOURCE_TOPIC" "$limit"
    return 0
  fi

  ensure_topic "$TARGET_TOPIC"
  docker compose exec -T kafka bash -lc \
    "/opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server '$BOOTSTRAP_SERVER' --topic '$SOURCE_TOPIC' --from-beginning --timeout-ms 2000 --max-messages '$limit' 2>/dev/null | /opt/kafka/bin/kafka-console-producer.sh --bootstrap-server '$BOOTSTRAP_SERVER' --topic '$TARGET_TOPIC' >/dev/null"
  printf '[PASS] Replayed up to %s message(s) from %s to %s\n' "$limit" "$SOURCE_TOPIC" "$TARGET_TOPIC"
}

main() {
  require_cmd docker
  require_cmd python3

  if ! compose_running kafka; then
    printf 'Kafka is not running; start the compose stack first.\n' >&2
    exit 1
  fi

  case "$COMMAND" in
    list)
      parse_list_args "$@"
      cmd_list
      ;;
    sample)
      parse_sample_args "$@"
      cmd_sample
      ;;
    replay)
      parse_replay_args "$@"
      cmd_replay
      ;;
    *)
      usage
      ;;
  esac
}

main "$@"
