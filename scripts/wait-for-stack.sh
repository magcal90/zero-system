#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

TIMEOUT_SEC="${STACK_WAIT_TIMEOUT_SEC:-420}"
SLEEP_SEC="${STACK_WAIT_INTERVAL_SEC:-5}"

if docker compose version >/dev/null 2>&1; then
  COMPOSE=(docker compose)
elif command -v docker-compose >/dev/null 2>&1; then
  COMPOSE=(docker-compose)
else
  echo "[wait-for-stack][FAIL] docker compose is required" >&2
  exit 1
fi

ENDPOINTS=(
  "event-service|http://localhost:8083/actuator/health"
  "wallet-service|http://localhost:8085/actuator/health"
  "wagering-service|http://localhost:8081/actuator/health"
  "pool-service|http://localhost:8082/actuator/health"
  "settlement-service|http://localhost:8084/actuator/health"
  "orchestrator-service|http://localhost:8087/actuator/health"
  "notification-service|http://localhost:8089/actuator/health"
  "event-info-service|http://localhost:8090/actuator/health"
  "online-sale-service|http://localhost:8091/actuator/health"
)

wait_http() {
  local name="$1"
  local url="$2"
  local start_ts now_ts
  start_ts="$(date +%s)"
  while true; do
    if curl -fsS "$url" >/dev/null 2>&1; then
      echo "[wait-for-stack][PASS] ${name}"
      return 0
    fi
    now_ts="$(date +%s)"
    if (( now_ts - start_ts >= TIMEOUT_SEC )); then
      echo "[wait-for-stack][FAIL] ${name} not healthy within ${TIMEOUT_SEC}s (${url})" >&2
      "${COMPOSE[@]}" ps "$name" || true
      "${COMPOSE[@]}" logs --tail=120 "$name" || true
      return 1
    fi
    sleep "$SLEEP_SEC"
  done
}

echo "[wait-for-stack] waiting for docker compose services..."
"${COMPOSE[@]}" ps

for item in "${ENDPOINTS[@]}"; do
  IFS='|' read -r name url <<<"$item"
  wait_http "$name" "$url"
done

if ! curl -fsS "http://localhost:18083/connectors" >/dev/null 2>&1; then
  echo "[wait-for-stack][FAIL] kafka-connect not ready at http://localhost:18083/connectors" >&2
  "${COMPOSE[@]}" ps connect || true
  "${COMPOSE[@]}" logs --tail=120 connect || true
  exit 1
fi

echo "[wait-for-stack][PASS] stack is healthy"
