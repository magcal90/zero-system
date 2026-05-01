#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

PROMQL_FILE="ops/observability/promql/log-006-mvp2-observability.promql"
ALERTS_FILE="ops/observability/alerts/log-007-mvp2-alert-rules.yaml"
METRICS_SMOKE_FILE="scripts/check_observability_metrics_smoke.sh"

fail() {
  echo "[OBS-QUERY-CHECK][FAIL] $*" >&2
  exit 1
}

pass() {
  echo "[OBS-QUERY-CHECK][PASS] $*"
}

for path in "$PROMQL_FILE" "$ALERTS_FILE" "$METRICS_SMOKE_FILE"; do
  [[ -f "$path" ]] || fail "missing file: $path"
done

extract_metrics() {
  local file="$1"
  if command -v rg >/dev/null 2>&1; then
    rg -o '((zero|orchestrator|wallet)_[a-z0-9_]+(_total|_bucket|_seconds|_milliseconds|_max)?)' "$file" | sort -u
  else
    grep -oE '((zero|orchestrator|wallet)_[a-z0-9_]+(_total|_bucket|_seconds|_milliseconds|_max)?)' "$file" | sort -u
  fi
}

promql_metrics="$(extract_metrics "$PROMQL_FILE" || true)"
alerts_metrics="$(extract_metrics "$ALERTS_FILE" || true)"
smoke_metrics="$(extract_metrics "$METRICS_SMOKE_FILE" || true)"

[[ -n "$promql_metrics" ]] || fail "no custom metrics detected in $PROMQL_FILE"
[[ -n "$alerts_metrics" ]] || fail "no custom metrics detected in $ALERTS_FILE"
[[ -n "$smoke_metrics" ]] || fail "no custom metrics detected in $METRICS_SMOKE_FILE"

missing_in_promql=0
while IFS= read -r metric; do
  [[ -n "$metric" ]] || continue
  if ! grep -Fxq "$metric" <<<"$promql_metrics"; then
    echo "[OBS-QUERY-CHECK][FAIL] alert metric missing from PromQL pack: $metric" >&2
    missing_in_promql=1
  fi
done <<<"$alerts_metrics"

if [[ "$missing_in_promql" -ne 0 ]]; then
  exit 1
fi

families=(
  "zero_kafka_record_processed_count_total"
  "zero_kafka_record_processed_latency_milliseconds"
  "orchestrator_workflow_command_count_total"
  "wallet_debit_count_total"
  "wallet_refund_count_total"
)

for family in "${families[@]}"; do
  if ! grep -Fq "$family" <<<"$promql_metrics$alerts_metrics$smoke_metrics"; then
    fail "critical observability family missing from packs/guards: $family"
  fi
done

pass "query/alert/smoke packs are consistent"
