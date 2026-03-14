#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

BOOTSTRAP_SERVER="${BOOTSTRAP_SERVER:-kafka:9092}"
MAX_MESSAGES="${MAX_MESSAGES:-3}"
CONNECT_URL="${CONNECT_URL:-http://localhost:18083}"
CONNECTOR_MANIFEST="${CONNECTOR_MANIFEST:-./infra/debezium/connectors/manifest.yaml}"
INT001_MODE=0
STRICT_MODE=0

for arg in "$@"; do
  case "$arg" in
    --int001)
      INT001_MODE=1
      STRICT_MODE=1
      ;;
    --strict)
      STRICT_MODE=1
      ;;
    *)
      printf 'Usage: %s [--int001] [--strict]\n' "$0" >&2
      exit 1
      ;;
  esac
done

require_cmd() {
  if ! command -v "$1" >/dev/null 2>&1; then
    printf 'Missing required command: %s\n' "$1" >&2
    exit 1
  fi
}

if docker compose version >/dev/null 2>&1; then
  DOCKER_COMPOSE=(docker compose)
elif command -v docker-compose >/dev/null 2>&1; then
  DOCKER_COMPOSE=(docker-compose)
else
  printf 'Missing required command: docker compose or docker-compose\n' >&2
  exit 1
fi

compose() {
  "${DOCKER_COMPOSE[@]}" "$@"
}

list_expected_connector_files() {
  python3 - <<'PY' "$CONNECTOR_MANIFEST" "$INT001_MODE"
from pathlib import Path
import sys

manifest = Path(sys.argv[1])
int001_mode = sys.argv[2] == "1"
if not manifest.exists():
    raise SystemExit(f"Missing connector manifest: {manifest}")

items = []
current = None
for raw in manifest.read_text(encoding="utf-8").splitlines():
    line = raw.rstrip()
    stripped = line.strip()
    if not stripped or stripped.startswith("#"):
        continue
    if stripped == "connectors:":
        continue
    if stripped.startswith("- "):
        if current:
            items.append(current)
        current = {}
        stripped = stripped[2:]
        if stripped:
            key, value = [part.strip() for part in stripped.split(":", 1)]
            current[key] = value
        continue
    if current is None or ":" not in stripped:
        continue
    key, value = [part.strip() for part in stripped.split(":", 1)]
    current[key] = value
if current:
    items.append(current)

def as_bool(value: str) -> bool:
    return value.lower() == "true"

for item in items:
    if not as_bool(item.get("emitsIntegrationEvents", "false")):
        continue
    if not as_bool(item.get("cdcDebeziumRequired", "false")):
        continue
    active_key = "activeInInt001" if int001_mode else "activeInLocalRuntime"
    if not as_bool(item.get(active_key, "false")):
        continue
    connector_file = item.get("connectorFile", "")
    if connector_file and connector_file.lower() != "null":
        print(connector_file)
PY
}

compose_running() {
  compose ps --status running "$1" >/dev/null 2>&1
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
  compose exec -T kafka /opt/kafka/bin/kafka-topics.sh \
    --bootstrap-server "$BOOTSTRAP_SERVER" \
    --describe \
    --topic "$topic" </dev/null >/dev/null 2>&1
}

topic_message_count() {
  local topic="$1"
  compose exec -T kafka /opt/kafka/bin/kafka-get-offsets.sh \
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
    mapfile -t connector_files < <(list_expected_connector_files)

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
  compose exec -T kafka /opt/kafka/bin/kafka-topics.sh \
    --bootstrap-server "$BOOTSTRAP_SERVER" \
    --describe \
    --topic "$topic" </dev/null || true

  compose exec -T kafka /opt/kafka/bin/kafka-console-consumer.sh \
    --bootstrap-server "$BOOTSTRAP_SERVER" \
    --topic "$topic" \
    --from-beginning \
    --timeout-ms 2000 \
    --max-messages "$MAX_MESSAGES" </dev/null 2>/dev/null || true
}

show_dlq_health() {
  local failures=0
  local topic
  local count
  local non_empty=0

  printf '\n=== DLQ Health ===\n'
  while IFS= read -r topic; do
    [[ -n "$topic" ]] || continue
    if topic_exists "$topic"; then
      count="$(topic_message_count "$topic")"
      if [[ "$count" -gt 0 ]]; then
        printf '[FAIL] %s contains %s message(s)\n' "$topic" "$count"
        non_empty=1
        failures=1
        compose exec -T kafka /opt/kafka/bin/kafka-console-consumer.sh \
          --bootstrap-server "$BOOTSTRAP_SERVER" \
          --topic "$topic" \
          --from-beginning \
          --timeout-ms 2000 \
          --max-messages "$MAX_MESSAGES" </dev/null 2>/dev/null || true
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

  if [[ "$non_empty" == "0" ]]; then
    printf '[PASS] No messages observed in expected DLQ topics\n'
  fi

  return "$failures"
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
  show_dlq_health
}

main "$@"
