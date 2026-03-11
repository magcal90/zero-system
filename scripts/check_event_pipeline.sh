#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

BOOTSTRAP_SERVER="${BOOTSTRAP_SERVER:-kafka:9092}"
MAX_MESSAGES="${MAX_MESSAGES:-3}"
CONNECT_URL="${CONNECT_URL:-http://localhost:18083}"
INT001_MODE=0

if [[ "${1:-}" == "--int001" ]]; then
  INT001_MODE=1
fi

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

show_connector_status() {
  if ! compose_running connect; then
    if [[ "$INT001_MODE" == "1" ]]; then
      printf 'Kafka Connect is required for INT-001 but the connect container is not running.\n' >&2
      return 1
    fi
    printf 'Kafka Connect is not running; skipping connector status.\n'
    return 0
  fi

  printf '\n=== Kafka Connect ===\n'
  if curl -fsS "${CONNECT_URL}/connectors" >/dev/null 2>&1; then
    local connector_files=("./infra/debezium/connectors/wallet-outbox.json")
    if [[ "$INT001_MODE" == "1" ]]; then
      connector_files+=("./infra/debezium/connectors/settlement-outbox.json")
    fi

    local connector_file
    local status_json
    for connector_file in "${connector_files[@]}"; do
      status_json="$(CONNECTOR_FILE="$connector_file" ./infra/debezium/scripts/status-wallet-connector.sh)"
      printf '%s\n' "$status_json"
      if [[ "$INT001_MODE" == "1" ]]; then
        python3 - <<'PY' <<<"$status_json"
import json
import sys

data = json.load(sys.stdin)
connector_state = data.get("connector", {}).get("state")
task_states = [task.get("state") for task in data.get("tasks", [])]
if connector_state != "RUNNING" or not task_states or any(state != "RUNNING" for state in task_states):
    raise SystemExit(1)
PY
      fi
    done
  else
    if [[ "$INT001_MODE" == "1" ]]; then
      printf 'Kafka Connect endpoint not reachable at %s\n' "$CONNECT_URL" >&2
      return 1
    fi
    printf 'Kafka Connect endpoint not reachable at %s\n' "$CONNECT_URL"
  fi
}

show_topic_sample() {
  local topic="$1"
  printf '\n--- %s ---\n' "$topic"
  docker compose exec -T kafka /opt/kafka/bin/kafka-topics.sh \
    --bootstrap-server "$BOOTSTRAP_SERVER" \
    --describe \
    --topic "$topic" || true

  docker compose exec -T kafka /opt/kafka/bin/kafka-console-consumer.sh \
    --bootstrap-server "$BOOTSTRAP_SERVER" \
    --topic "$topic" \
    --from-beginning \
    --timeout-ms 2000 \
    --max-messages "$MAX_MESSAGES" 2>/dev/null || true
}

main() {
  require_cmd docker
  require_cmd python3

  if ! compose_running kafka; then
    printf 'Kafka is not running; start the compose stack first.\n' >&2
    exit 1
  fi

  if [[ "$INT001_MODE" == "1" ]]; then
    printf 'Inspecting INT-001 Kafka topics\n'
  else
    printf 'Inspecting Kafka topics from docs/contracts/events/event-catalog.yaml\n'
  fi

  while IFS= read -r topic; do
    [[ -n "$topic" ]] || continue
    show_topic_sample "$topic"
  done < <(list_topics)

  show_connector_status
}

main "$@"
