#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

BOOTSTRAP_SERVER="${BOOTSTRAP_SERVER:-kafka:9092}"
MAX_MESSAGES=50
INT001_MODE=0
OUTPUT_JSON=0
TOPICS=()

usage() {
  local exit_code="${1:-1}"
  cat <<'EOF' >&2
Usage:
  scripts/dlq_triage_summary.sh [--int001] [--topic <topic>] [--max-messages N] [--json]

Examples:
  scripts/dlq_triage_summary.sh --int001
  scripts/dlq_triage_summary.sh --topic zero.wallet.cmd.v1.dlq --max-messages 200 --json

Notes:
  - Reads messages from Kafka DLQ topics and groups by triage reason.
  - Prefers explicit reason fields when available; falls back to pattern classification.
EOF
  exit "$exit_code"
}

while [[ $# -gt 0 ]]; do
  case "$1" in
    --int001)
      INT001_MODE=1
      shift
      ;;
    --topic)
      [[ $# -ge 2 ]] || usage
      TOPICS+=("$2")
      shift 2
      ;;
    --max-messages)
      [[ $# -ge 2 ]] || usage
      MAX_MESSAGES="$2"
      shift 2
      ;;
    --json)
      OUTPUT_JSON=1
      shift
      ;;
    --help|-h)
      usage 0
      ;;
    *)
      usage
      ;;
  esac
done

if [[ "${#TOPICS[@]}" -eq 0 ]]; then
  if [[ "$INT001_MODE" -eq 1 ]]; then
    TOPICS=(
      "zero.event.evt.v1.dlq"
      "zero.wagering.evt.v1.dlq"
      "zero.pool.evt.v1.dlq"
      "zero.dividend.evt.v1.dlq"
      "zero.settlement.evt.v1.dlq"
      "zero.wallet.cmd.v1.dlq"
      "zero.wallet.evt.v1.dlq"
    )
  else
    usage
  fi
fi

TMP_FILE="$(mktemp)"
trap 'rm -f "$TMP_FILE"' EXIT

for topic in "${TOPICS[@]}"; do
  docker compose exec -T kafka /opt/kafka/bin/kafka-topics.sh \
    --bootstrap-server "$BOOTSTRAP_SERVER" \
    --describe \
    --topic "$topic" >/dev/null 2>&1 || continue

  docker compose exec -T kafka /opt/kafka/bin/kafka-console-consumer.sh \
    --bootstrap-server "$BOOTSTRAP_SERVER" \
    --topic "$topic" \
    --from-beginning \
    --property print.value=true \
    --timeout-ms 4000 \
    --max-messages "$MAX_MESSAGES" </dev/null 2>/dev/null \
    | sed "s/^/${topic}\t/" >>"$TMP_FILE" || true
done

python3 - "$TMP_FILE" "$OUTPUT_JSON" <<'PY'
from __future__ import annotations

import collections
import json
import re
import sys
from pathlib import Path

path = Path(sys.argv[1])
output_json = sys.argv[2] == "1"

category_counts: dict[str, int] = collections.Counter()
topic_counts: dict[str, dict[str, int]] = collections.defaultdict(collections.Counter)


def classify_reason(payload_text: str) -> str:
    text = payload_text.strip()
    if not text:
        return "EMPTY_PAYLOAD"
    try:
        obj = json.loads(text)
    except json.JSONDecodeError:
        obj = None

    if isinstance(obj, dict):
        reason = (
            obj.get("errorReason")
            or obj.get("reason")
            or ((obj.get("metadata") or {}).get("reason") if isinstance(obj.get("metadata"), dict) else None)
        )
        if isinstance(reason, str) and reason.strip():
            return reason.strip().upper()

    patterns = [
        (r"VALIDATION", "VALIDATION_ERROR"),
        (r"WALLET_NOT_FOUND", "WALLET_NOT_FOUND"),
        (r"INSUFFICIENT", "INSUFFICIENT_FUNDS"),
        (r"DUPLICATE", "DUPLICATE"),
        (r"TIMEOUT", "TIMEOUT"),
        (r"ORDER|OUT_OF_ORDER", "ORDERING"),
        (r"IDEMPOT", "IDEMPOTENCY"),
    ]
    upper = text.upper()
    for pattern, category in patterns:
        if re.search(pattern, upper):
            return category
    return "UNKNOWN"


if not path.exists() or path.stat().st_size == 0:
    if output_json:
        print(json.dumps({"message": "no sampled DLQ messages", "counts": {}}, indent=2))
    else:
        print("No sampled DLQ messages.")
    raise SystemExit(0)

for line in path.read_text(encoding="utf-8").splitlines():
    if "\t" not in line:
        continue
    topic, payload = line.split("\t", 1)
    category = classify_reason(payload)
    category_counts[category] += 1
    topic_counts[topic][category] += 1

if output_json:
    output = {
        "totalMessages": sum(category_counts.values()),
        "categories": dict(sorted(category_counts.items(), key=lambda item: (-item[1], item[0]))),
        "topics": {
            topic: dict(sorted(counts.items(), key=lambda item: (-item[1], item[0])))
            for topic, counts in sorted(topic_counts.items())
        },
    }
    print(json.dumps(output, indent=2))
else:
    total = sum(category_counts.values())
    print(f"DLQ triage summary (sampled messages={total})")
    for category, count in sorted(category_counts.items(), key=lambda item: (-item[1], item[0])):
        print(f"  {category}: {count}")
    print()
    for topic in sorted(topic_counts.keys()):
        print(topic)
        for category, count in sorted(topic_counts[topic].items(), key=lambda item: (-item[1], item[0])):
            print(f"  - {category}: {count}")
PY
