#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "${ROOT_DIR}"

BOOT_WAIT_SECONDS="${LGTM_BOOT_WAIT_SECONDS:-180}"
CHECK_INTERVAL_SECONDS="${LGTM_BOOT_CHECK_INTERVAL_SECONDS:-2}"
HEALTH_URL="${LGTM_HEALTH_URL:-http://localhost:3000/api/health}"
ONLINE_SALE_HEALTH_URL="${ONLINE_SALE_HEALTH_URL:-http://localhost:8091/actuator/health}"
OUT_FILE="${LGTM_RUNTIME_READINESS_OUT:-/tmp/lgtm-runtime-readiness.json}"
LOG_FILE="${LGTM_RUNTIME_READINESS_LOG:-/tmp/lgtm-runtime-readiness.log}"
TELEMETRY_SERVICES=(
  event-service
  wallet-service
  wagering-service
  pool-service
  dividend-service
  settlement-service
  notification-service
  event-info-service
  online-sale-service
  orchestrator-service
)

if docker compose version >/dev/null 2>&1; then
  DOCKER_COMPOSE=(docker compose)
elif command -v docker-compose >/dev/null 2>&1; then
  DOCKER_COMPOSE=(docker-compose)
else
  echo "Missing required command: docker compose or docker-compose" >&2
  exit 1
fi

compose_lgtm() {
  "${DOCKER_COMPOSE[@]}" -f docker-compose.yml -f docker-compose.lgtm.yml "$@"
}

emit_summary() {
  local status="$1"
  local message="$2"
  python3 - "$OUT_FILE" "$status" "$message" "$HEALTH_URL" "$ONLINE_SALE_HEALTH_URL" "$LOG_FILE" <<'PY'
import json
import sys
from datetime import datetime, timezone
from pathlib import Path

out_file = Path(sys.argv[1])
status = sys.argv[2]
message = sys.argv[3]
health_url = sys.argv[4]
online_sale_health_url = sys.argv[5]
log_file = sys.argv[6]

payload = {
    "generatedAt": datetime.now(timezone.utc).isoformat().replace("+00:00", "Z"),
    "status": status,
    "message": message,
    "healthUrl": health_url,
    "onlineSaleHealthUrl": online_sale_health_url,
    "logPath": log_file,
}
out_file.write_text(json.dumps(payload, indent=2), encoding="utf-8")
print(f"[lgtm-ready] summary={out_file} status={status}")
PY
}

wait_for_http() {
  local url="$1"
  local deadline=$(( $(date +%s) + BOOT_WAIT_SECONDS ))
  while (( "$(date +%s)" < deadline )); do
    if curl -fsS "${url}" >/dev/null 2>&1; then
      return 0
    fi
    sleep "${CHECK_INTERVAL_SECONDS}"
  done
  return 1
}

echo "[lgtm-ready] starting lgtm + telemetry services with overlay"
# Recreate app services under the overlay so the OTLP endpoint env is applied
# even when earlier readiness phases started the base compose stack first.
compose_lgtm up -d lgtm "${TELEMETRY_SERVICES[@]}" >/dev/null

if ! wait_for_http "${HEALTH_URL}"; then
  {
    echo "=== compose ps lgtm ==="
    compose_lgtm ps lgtm || true
    echo
    echo "=== compose logs lgtm (tail=220) ==="
    compose_lgtm logs --no-color --tail=220 lgtm || true
  } >"${LOG_FILE}" 2>&1
  emit_summary "FAIL" "lgtm-health-timeout"
  echo "[lgtm-ready][FAIL] LGTM/Grafana health endpoint did not become ready: ${HEALTH_URL}" >&2
  exit 1
fi

if ! wait_for_http "${ONLINE_SALE_HEALTH_URL}"; then
  {
    echo "=== compose ps online-sale-service ==="
    compose_lgtm ps online-sale-service || true
    echo
    echo "=== compose logs online-sale-service (tail=220) ==="
    compose_lgtm logs --no-color --tail=220 online-sale-service || true
  } >"${LOG_FILE}" 2>&1
  emit_summary "FAIL" "online-sale-health-timeout"
  echo "[lgtm-ready][FAIL] online-sale health endpoint did not become ready: ${ONLINE_SALE_HEALTH_URL}" >&2
  exit 1
fi

emit_summary "PASS" "lgtm-ready"
echo "[lgtm-ready][PASS] ${HEALTH_URL} and ${ONLINE_SALE_HEALTH_URL}"
