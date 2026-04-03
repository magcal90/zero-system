#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

OUT_FILE="${1:-/tmp/observability-metrics-smoke.txt}"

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
  '^zero_kafka_record_processed_latency_seconds(_count|_sum|_bucket|_max)'
  '^orchestrator_workflow_command_count_total'
)

optional_patterns=(
  '^wallet_.*debit.*count_total'
  '^wallet_.*refund.*count_total'
)

tmp_metrics="$(mktemp)"
trap 'rm -f "$tmp_metrics"' EXIT

echo "[metrics-smoke] scraping /actuator/prometheus from known service ports..."
for port in "${PORTS[@]}"; do
  url="http://localhost:${port}/actuator/prometheus"
  if curl -fsS --max-time 4 "$url" >> "$tmp_metrics"; then
    echo "  - scraped $url"
    echo >> "$tmp_metrics"
  else
    echo "  - skipped $url (unreachable or non-prometheus response)"
  fi
done

if [[ ! -s "$tmp_metrics" ]]; then
  echo "[FAIL] no prometheus metrics could be scraped from service endpoints" >&2
  exit 1
fi

missing=0
{
  echo "Observability metrics smoke report"
  echo "generatedAt=$(date -u +%Y-%m-%dT%H:%M:%SZ)"
  echo
} > "$OUT_FILE"

for pattern in "${required_patterns[@]}"; do
  if grep -Eq "$pattern" "$tmp_metrics"; then
    echo "[PASS] pattern present: $pattern" | tee -a "$OUT_FILE"
  else
    echo "[FAIL] pattern missing: $pattern" | tee -a "$OUT_FILE"
    missing=1
  fi
done

for pattern in "${optional_patterns[@]}"; do
  if grep -Eq "$pattern" "$tmp_metrics"; then
    echo "[PASS] optional pattern present: $pattern" | tee -a "$OUT_FILE"
  else
    echo "[WARN] optional pattern missing for this run: $pattern" | tee -a "$OUT_FILE"
  fi
done

if [[ "$missing" -ne 0 ]]; then
  exit 1
fi

echo "[PASS] observability metrics smoke passed: $OUT_FILE"
