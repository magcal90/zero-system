#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "${ROOT_DIR}"

WORKFLOW_API_URL="${WORKFLOW_API_URL:-http://localhost:8087}"
BOOT_WAIT_SECONDS="${ORCHESTRATOR_BOOT_WAIT_SECONDS:-180}"
CHECK_INTERVAL_SECONDS="${ORCHESTRATOR_BOOT_CHECK_INTERVAL_SECONDS:-2}"
BUILD_ON_DEMAND="${ORCHESTRATOR_BUILD_ON_DEMAND:-true}"
SKIP_COMPOSE_BUILD="${SKIP_COMPOSE_BUILD:-false}"
OUT_FILE="${ORCHESTRATOR_RUNTIME_READINESS_OUT:-/tmp/orchestrator-runtime-readiness.json}"
LOG_FILE="${ORCHESTRATOR_RUNTIME_READINESS_LOG:-/tmp/orchestrator-runtime-readiness.log}"

if [[ "${SKIP_COMPOSE_BUILD,,}" == "true" ]]; then
  BUILD_ON_DEMAND=false
fi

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

deadline_after() {
  local seconds="$1"
  echo $(( $(date +%s) + seconds ))
}

wait_for_postgres() {
  local deadline
  deadline="$(deadline_after "${BOOT_WAIT_SECONDS}")"
  while (( "$(date +%s)" < deadline )); do
    if compose exec -T postgres pg_isready -U postgres -d postgres >/dev/null 2>&1; then
      return 0
    fi
    sleep "${CHECK_INTERVAL_SECONDS}"
  done
  return 1
}

wait_for_http() {
  local url="$1"
  local deadline
  deadline="$(deadline_after "${BOOT_WAIT_SECONDS}")"
  while (( "$(date +%s)" < deadline )); do
    if curl -fsS "${url}" >/dev/null 2>&1; then
      return 0
    fi
    sleep "${CHECK_INTERVAL_SECONDS}"
  done
  return 1
}

emit_summary() {
  local status="$1"
  local message="$2"
  python3 - "$OUT_FILE" "$status" "$message" "$WORKFLOW_API_URL" "$LOG_FILE" <<'PY'
import json
import sys
from datetime import datetime, timezone
from pathlib import Path

out_file = Path(sys.argv[1])
status = sys.argv[2]
message = sys.argv[3]
workflow_api_url = sys.argv[4]
log_file = sys.argv[5]

payload = {
    "generatedAt": datetime.now(timezone.utc).isoformat().replace("+00:00", "Z"),
    "status": status,
    "message": message,
    "workflowApiUrl": workflow_api_url,
    "logPath": log_file,
}
out_file.write_text(json.dumps(payload, indent=2), encoding="utf-8")
print(f"[orchestrator-ready] summary={out_file} status={status}")
PY
}

echo "[orchestrator-ready] ensuring prerequisite infrastructure"
compose up -d postgres kafka connect >/dev/null

if ! wait_for_postgres; then
  compose logs --no-color --tail=200 postgres >"${LOG_FILE}" 2>&1 || true
  emit_summary "FAIL" "postgres-not-ready"
  echo "[orchestrator-ready][FAIL] postgres did not become ready in time" >&2
  exit 1
fi

echo "[orchestrator-ready] ensuring orchestrator role/database"
if ! compose exec -T postgres psql -U postgres -d postgres -tAc "SELECT 1 FROM pg_roles WHERE rolname = 'orchestrator'" | grep -q 1; then
  compose exec -T postgres psql -U postgres -d postgres -v ON_ERROR_STOP=1 -c \
    "CREATE ROLE orchestrator LOGIN PASSWORD 'orchestrator';" >/dev/null
fi
if ! compose exec -T postgres psql -U postgres -d postgres -tAc "SELECT 1 FROM pg_database WHERE datname = 'orchestrator'" | grep -q 1; then
  compose exec -T postgres psql -U postgres -d postgres -v ON_ERROR_STOP=1 -c \
    "CREATE DATABASE orchestrator OWNER orchestrator;" >/dev/null
fi

echo "[orchestrator-ready] starting orchestrator-service"
if [[ "${BUILD_ON_DEMAND}" == "true" ]]; then
  compose up -d --build orchestrator-service >/dev/null
else
  compose up -d orchestrator-service >/dev/null
fi

if ! wait_for_http "${WORKFLOW_API_URL}/actuator/health"; then
  {
    echo "=== compose ps orchestrator-service ==="
    compose ps orchestrator-service || true
    echo
    echo "=== compose logs orchestrator-service (tail=220) ==="
    compose logs --no-color --tail=220 orchestrator-service || true
  } >"${LOG_FILE}" 2>&1
  emit_summary "FAIL" "orchestrator-health-timeout"
  echo "[orchestrator-ready][FAIL] orchestrator health endpoint did not become ready in time: ${WORKFLOW_API_URL}/actuator/health" >&2
  exit 1
fi

emit_summary "PASS" "orchestrator-ready"
echo "[orchestrator-ready][PASS] ${WORKFLOW_API_URL}/actuator/health"
