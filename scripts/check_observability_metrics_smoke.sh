#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

OUT_FILE="${1:-/tmp/observability-metrics-smoke.txt}"
JSON_OUT_FILE="${2:-/tmp/observability-metrics-smoke.json}"
MIN_SCRAPED_ENDPOINTS="${MIN_SCRAPED_ENDPOINTS:-5}"
MIN_PATTERN_MATCHES="${MIN_PATTERN_MATCHES:-1}"

PORTS=(
  8081 # wagering-service
  8082 # pool-service
  8083 # event-service
  8084 # settlement-service
  8085 # wallet-service
  8086 # dividend-service
  8087 # orchestrator-service
  8089 # notification-service
  8090 # event-info-service
)

required_patterns=(
  '^zero_kafka_record_processed_count_total'
  '^zero_kafka_record_processed_latency_(seconds|milliseconds)(_count|_sum|_bucket|_max)'
  '^orchestrator_workflow_command_count_total'
  '^wallet_debit_count_total'
  '^wallet_refund_count_total'
)

tmp_metrics="$(mktemp)"
tmp_success="$(mktemp)"
tmp_failure="$(mktemp)"
trap 'rm -f "$tmp_metrics" "$tmp_success" "$tmp_failure"' EXIT

echo "[metrics-smoke] scraping /actuator/prometheus from known service ports..."
for port in "${PORTS[@]}"; do
  url="http://localhost:${port}/actuator/prometheus"
  if curl -fsS --max-time 4 "$url" >> "$tmp_metrics"; then
    echo "  - scraped $url"
    echo "$url" >> "$tmp_success"
    echo >> "$tmp_metrics"
  else
    echo "  - skipped $url (unreachable or non-prometheus response)"
    echo "$url" >> "$tmp_failure"
  fi
done

scraped_count="$(wc -l < "$tmp_success" | tr -d ' ')"
failed_count="$(wc -l < "$tmp_failure" | tr -d ' ')"

if [[ ! -s "$tmp_metrics" ]]; then
  echo "[FAIL] no prometheus metrics could be scraped from service endpoints" | tee -a "$OUT_FILE" >&2
  echo "scrapedCount=${scraped_count} failedCount=${failed_count}" | tee -a "$OUT_FILE" >&2
  if [[ -s "$tmp_failure" ]]; then
    echo "failedEndpoints:" | tee -a "$OUT_FILE" >&2
    sed 's/^/  - /' "$tmp_failure" | tee -a "$OUT_FILE" >&2
  fi
  python3 - "$JSON_OUT_FILE" "$scraped_count" "$failed_count" "FAIL" <<'PY'
import json
import sys
from datetime import datetime, timezone

path, scraped, failed, status = sys.argv[1], int(sys.argv[2]), int(sys.argv[3]), sys.argv[4]
payload = {
    "generatedAt": datetime.now(timezone.utc).isoformat().replace("+00:00", "Z"),
    "status": status,
    "scrapedCount": scraped,
    "failedCount": failed,
}
with open(path, "w", encoding="utf-8") as f:
    json.dump(payload, f, indent=2)
PY
  exit 1
fi

missing=0
{
  echo "Observability metrics smoke report"
  echo "generatedAt=$(date -u +%Y-%m-%dT%H:%M:%SZ)"
  echo "minScrapedEndpoints=${MIN_SCRAPED_ENDPOINTS}"
  echo "minPatternMatches=${MIN_PATTERN_MATCHES}"
  echo "scrapedCount=${scraped_count}"
  echo "failedCount=${failed_count}"
  echo
} > "$OUT_FILE"

if (( scraped_count < MIN_SCRAPED_ENDPOINTS )); then
  echo "[FAIL] scraped endpoints below floor: scraped=${scraped_count}, required=${MIN_SCRAPED_ENDPOINTS}" | tee -a "$OUT_FILE"
  if [[ -s "$tmp_failure" ]]; then
    echo "failedEndpoints:" | tee -a "$OUT_FILE"
    sed 's/^/  - /' "$tmp_failure" | tee -a "$OUT_FILE"
  fi
  missing=1
else
  echo "[PASS] scraped endpoints floor satisfied: scraped=${scraped_count}, required=${MIN_SCRAPED_ENDPOINTS}" | tee -a "$OUT_FILE"
fi

for pattern in "${required_patterns[@]}"; do
  count="$(grep -Ec "$pattern" "$tmp_metrics" || true)"
  if (( count >= MIN_PATTERN_MATCHES )); then
    echo "[PASS] pattern present: $pattern (matches=${count})" | tee -a "$OUT_FILE"
  else
    echo "[FAIL] pattern missing: $pattern (matches=${count}, required=${MIN_PATTERN_MATCHES})" | tee -a "$OUT_FILE"
    missing=1
  fi
done

if [[ "$missing" -ne 0 ]]; then
  python3 - "$JSON_OUT_FILE" "$scraped_count" "$failed_count" "FAIL" <<'PY'
import json
import sys
from datetime import datetime, timezone

path, scraped, failed, status = sys.argv[1], int(sys.argv[2]), int(sys.argv[3]), sys.argv[4]
payload = {
    "generatedAt": datetime.now(timezone.utc).isoformat().replace("+00:00", "Z"),
    "status": status,
    "scrapedCount": scraped,
    "failedCount": failed,
}
with open(path, "w", encoding="utf-8") as f:
    json.dump(payload, f, indent=2)
PY
  exit 1
fi

python3 - "$JSON_OUT_FILE" "$scraped_count" "$failed_count" "PASS" <<'PY'
import json
import sys
from datetime import datetime, timezone

path, scraped, failed, status = sys.argv[1], int(sys.argv[2]), int(sys.argv[3]), sys.argv[4]
payload = {
    "generatedAt": datetime.now(timezone.utc).isoformat().replace("+00:00", "Z"),
    "status": status,
    "scrapedCount": scraped,
    "failedCount": failed,
}
with open(path, "w", encoding="utf-8") as f:
    json.dump(payload, f, indent=2)
PY

echo "[PASS] observability metrics smoke passed: $OUT_FILE"
echo "[PASS] observability metrics smoke summary: $JSON_OUT_FILE"
