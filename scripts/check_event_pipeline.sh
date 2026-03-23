#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

BOOTSTRAP_SERVER="${BOOTSTRAP_SERVER:-kafka:9092}"
MAX_MESSAGES="${MAX_MESSAGES:-3}"
CONNECT_URL="${CONNECT_URL:-http://localhost:18083}"
CONNECTOR_MANIFEST="${CONNECTOR_MANIFEST:-./infra/debezium/connectors/manifest.yaml}"
CONNECTOR_LAG_WARN_BYTES="${CONNECTOR_LAG_WARN_BYTES:-16777216}"
CONNECTOR_LAG_FAIL_BYTES="${CONNECTOR_LAG_FAIL_BYTES:-67108864}"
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

list_expected_connector_entries() {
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
    service = item.get("service", "unknown")
    connector_file = item.get("connectorFile", "")
    if connector_file and connector_file.lower() != "null":
        print(f"{service}\t{connector_file}")
PY
}

connector_slot_name() {
  local connector_file="$1"
  python3 - <<'PY' "$connector_file"
import json
import sys

with open(sys.argv[1], "r", encoding="utf-8") as fh:
    data = json.load(fh)
slot_name = data.get("config", {}).get("slot.name")
if slot_name:
    print(slot_name)
PY
}

slot_lag_bytes() {
  local slot_name="$1"
  compose exec -T postgres psql -U postgres -d postgres -tA \
    -c "SELECT COALESCE(pg_wal_lsn_diff(pg_current_wal_lsn(), restart_lsn)::bigint, -1) FROM pg_replication_slots WHERE slot_name = '$slot_name' LIMIT 1;" \
    </dev/null 2>/dev/null | tr -d '[:space:]'
}

show_connector_lag_health() {
  local connector_entries=("$@")
  local failures=0
  local warnings=0
  local entry
  local service
  local connector_file
  local slot_name
  local lag_bytes

  printf '\n=== Debezium Slot Lag Health ===\n'
  printf 'Thresholds: warn>=%s bytes fail>=%s bytes\n' "$CONNECTOR_LAG_WARN_BYTES" "$CONNECTOR_LAG_FAIL_BYTES"

  if ! compose_running postgres; then
    if [[ "$STRICT_MODE" == "1" ]]; then
      printf '[FAIL] postgres container is not running; cannot evaluate Debezium slot lag\n'
      return 1
    fi
    printf '[WARN] postgres container is not running; skipping Debezium slot lag checks\n'
    return 0
  fi

  for entry in "${connector_entries[@]}"; do
    service="${entry%%$'\t'*}"
    connector_file="${entry#*$'\t'}"
    slot_name="$(connector_slot_name "$connector_file" || true)"
    if [[ -z "$slot_name" ]]; then
      if [[ "$STRICT_MODE" == "1" ]]; then
        printf '[FAIL] %s has no slot.name in %s\n' "$service" "$connector_file"
        failures=1
      else
        printf '[WARN] %s has no slot.name in %s\n' "$service" "$connector_file"
        warnings=1
      fi
      continue
    fi

    lag_bytes="$(slot_lag_bytes "$slot_name" || true)"
    if [[ -z "$lag_bytes" || "$lag_bytes" == "-1" ]]; then
      if [[ "$STRICT_MODE" == "1" ]]; then
        printf '[FAIL] %s slot %s not found in pg_replication_slots\n' "$service" "$slot_name"
        failures=1
      else
        printf '[WARN] %s slot %s not found in pg_replication_slots\n' "$service" "$slot_name"
        warnings=1
      fi
      continue
    fi

    if (( lag_bytes >= CONNECTOR_LAG_FAIL_BYTES )); then
      printf '[FAIL] %s slot %s lag=%s bytes\n' "$service" "$slot_name" "$lag_bytes"
      failures=1
    elif (( lag_bytes >= CONNECTOR_LAG_WARN_BYTES )); then
      printf '[WARN] %s slot %s lag=%s bytes\n' "$service" "$slot_name" "$lag_bytes"
      warnings=1
    else
      printf '[PASS] %s slot %s lag=%s bytes\n' "$service" "$slot_name" "$lag_bytes"
    fi
  done

  if [[ "$failures" == "0" && "$warnings" == "0" ]]; then
    printf '[PASS] All checked Debezium slots are below warning threshold\n'
  fi

  return "$failures"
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
  local connector_failures=0
  local lag_failures=0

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
    mapfile -t connector_entries < <(list_expected_connector_entries)

    local entry
    local service
    local connector_file
    local status_json
    for entry in "${connector_entries[@]}"; do
      service="${entry%%$'\t'*}"
      connector_file="${entry#*$'\t'}"
      printf '\n[%s] %s\n' "$service" "$connector_file"
      status_json="$(CONNECTOR_FILE="$connector_file" ./infra/debezium/scripts/status-wallet-connector.sh)"
      printf '%s\n' "$status_json"
      if [[ "$INT001_MODE" == "1" ]]; then
        if ! python3 - <<'PY' <<<"$status_json"
import json
import sys

data = json.load(sys.stdin)
connector_state = data.get("connector", {}).get("state")
task_states = [task.get("state") for task in data.get("tasks", [])]
if connector_state != "RUNNING" or not task_states or any(state != "RUNNING" for state in task_states):
    raise SystemExit(1)
PY
        then
          printf '[FAIL] connector state check failed for %s\n' "$service"
          connector_failures=1
        fi
      fi
    done

    if ! show_connector_lag_health "${connector_entries[@]}"; then
      lag_failures=1
    fi
  else
    if [[ "$INT001_MODE" == "1" ]]; then
      printf 'Kafka Connect endpoint not reachable at %s\n' "$CONNECT_URL" >&2
      return 1
    fi
    printf 'Kafka Connect endpoint not reachable at %s\n' "$CONNECT_URL"
  fi

  if [[ "$connector_failures" == "1" || "$lag_failures" == "1" ]]; then
    return 1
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
