#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

WARN_LAG="${CONSUMER_LAG_WARN:-100}"
FAIL_LAG="${CONSUMER_LAG_FAIL:-1000}"

if docker compose version >/dev/null 2>&1; then
  DOCKER_COMPOSE=(docker compose)
elif command -v docker-compose >/dev/null 2>&1; then
  DOCKER_COMPOSE=(docker-compose)
else
  echo "Missing required command: docker compose or docker-compose" >&2
  exit 1
fi

compose() {
  "${DOCKER_COMPOSE[@]}" "$@"
}

groups=(
  "wagering-roll-bet-continued"
  "orchestrator-service"
  "pool-register-requested"
  "wallet-debit-requested"
  "settlement-bet-placed"
)

echo "=== Consumer Lag SLO ==="
echo "Thresholds: warn>=${WARN_LAG}, fail>=${FAIL_LAG}"

failures=0
warnings=0

for group in "${groups[@]}"; do
  output="$(compose exec -T kafka /opt/kafka/bin/kafka-consumer-groups.sh --bootstrap-server kafka:9092 --describe --group "$group" 2>/dev/null || true)"
  if [[ -z "$output" || "$output" == *"does not exist"* ]]; then
    echo "[WARN] group=${group} missing; skipping"
    warnings=1
    continue
  fi
  max_lag="$(printf '%s\n' "$output" | awk 'NR>1 && $0 !~ /TOPIC/ {if ($(NF) ~ /^[0-9]+$/ && $(NF) > max) max=$(NF)} END {print max+0}')"
  if (( max_lag >= FAIL_LAG )); then
    echo "[FAIL] group=${group} maxLag=${max_lag}"
    failures=1
  elif (( max_lag >= WARN_LAG )); then
    echo "[WARN] group=${group} maxLag=${max_lag}"
    warnings=1
  else
    echo "[PASS] group=${group} maxLag=${max_lag}"
  fi
done

if (( failures == 1 )); then
  exit 1
fi
if (( warnings == 1 )); then
  exit 0
fi

echo "[PASS] Consumer lag SLO checks passed."
