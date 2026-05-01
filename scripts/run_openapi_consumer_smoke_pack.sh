#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

MODE="warn"
RUNTIME=1
OUTPUT_JSON="${OPENAPI_SMOKE_OUTPUT:-/tmp/openapi-smoke-summary.json}"
RUNTIME_BOOTSTRAP_LOG="${OPENAPI_SMOKE_RUNTIME_BOOTSTRAP_LOG:-/tmp/openapi-smoke-runtime-bootstrap.log}"
SKIP_COMPOSE_BUILD="${SKIP_COMPOSE_BUILD:-false}"
OPENAPI_RUNTIME_WAIT_SEC="${OPENAPI_RUNTIME_WAIT_SEC:-240}"
OPENAPI_RUNTIME_CHECK_RETRIES="${OPENAPI_RUNTIME_CHECK_RETRIES:-6}"
OPENAPI_RUNTIME_CHECK_RETRY_SLEEP_SEC="${OPENAPI_RUNTIME_CHECK_RETRY_SLEEP_SEC:-2}"

usage() {
  cat <<'EOF'
Usage: ./scripts/run_openapi_consumer_smoke_pack.sh [--warn-only|--strict] [--skip-runtime] [--output PATH]

Runs OpenAPI lint + contract tests and optional runtime smoke requests aligned to documented endpoints.
EOF
}

while [[ $# -gt 0 ]]; do
  case "$1" in
    --warn-only)
      MODE="warn"
      shift
      ;;
    --strict)
      MODE="strict"
      shift
      ;;
    --skip-runtime)
      RUNTIME=0
      shift
      ;;
    --output)
      OUTPUT_JSON="$2"
      shift 2
      ;;
    -h|--help)
      usage
      exit 0
      ;;
    *)
      echo "Unknown argument: $1" >&2
      usage >&2
      exit 1
      ;;
  esac
done

run_case() {
  local name="$1"
  shift
  local log_file="/tmp/openapi-smoke-${name}.log"
  if "$@" >"$log_file" 2>&1; then
    echo "{\"name\":\"$name\",\"status\":\"PASS\",\"log\":\"$log_file\"}"
  else
    echo "{\"name\":\"$name\",\"status\":\"FAIL\",\"log\":\"$log_file\"}"
  fi
}

if docker compose version >/dev/null 2>&1; then
  DOCKER_COMPOSE=(docker compose)
elif command -v docker-compose >/dev/null 2>&1; then
  DOCKER_COMPOSE=(docker-compose)
else
  DOCKER_COMPOSE=()
fi

compose() {
  "${DOCKER_COMPOSE[@]}" "$@"
}

wait_for_http() {
  local url="$1"
  local timeout_sec="${2:-120}"
  local interval_sec=2
  local start_ts
  start_ts="$(date +%s)"
  while true; do
    if curl -fsS "$url" >/dev/null 2>&1; then
      return 0
    fi
    if (( "$(date +%s)" - start_ts >= timeout_sec )); then
      return 1
    fi
    sleep "$interval_sec"
  done
}

ensure_runtime_services() {
  # If all expected runtime endpoints are already reachable, keep current state.
  if wait_for_http "http://localhost:8081/actuator/health" 1 \
    && wait_for_http "http://localhost:8085/actuator/health" 1 \
    && wait_for_http "http://localhost:8083/actuator/health" 1 \
    && wait_for_http "http://localhost:8082/actuator/health" 1 \
    && wait_for_http "http://localhost:8084/actuator/health" 1 \
    && wait_for_http "http://localhost:8087/actuator/health" 1 \
    && wait_for_http "http://localhost:8089/actuator/health" 1 \
    && wait_for_http "http://localhost:8091/actuator/health" 1; then
    return 0
  fi

  if [[ "${#DOCKER_COMPOSE[@]}" -eq 0 ]]; then
    return 1
  fi

  echo "[INFO] Runtime endpoints unavailable; restoring runtime services..." >"$RUNTIME_BOOTSTRAP_LOG"
  if [[ "${SKIP_COMPOSE_BUILD,,}" == "true" ]]; then
    if ! compose up -d \
      postgres kafka connect \
      wagering-service wallet-service event-service pool-service settlement-service orchestrator-service notification-service online-sale-service >>"$RUNTIME_BOOTSTRAP_LOG" 2>&1; then
      return 1
    fi
  else
    if ! compose up -d --build \
      postgres kafka connect \
      wagering-service wallet-service event-service pool-service settlement-service orchestrator-service notification-service online-sale-service >>"$RUNTIME_BOOTSTRAP_LOG" 2>&1; then
      return 1
    fi
  fi

  wait_for_http "http://localhost:8081/actuator/health" "${OPENAPI_RUNTIME_WAIT_SEC}" \
    && wait_for_http "http://localhost:8085/actuator/health" "${OPENAPI_RUNTIME_WAIT_SEC}" \
    && wait_for_http "http://localhost:8083/actuator/health" "${OPENAPI_RUNTIME_WAIT_SEC}" \
    && wait_for_http "http://localhost:8082/actuator/health" "${OPENAPI_RUNTIME_WAIT_SEC}" \
    && wait_for_http "http://localhost:8084/actuator/health" "${OPENAPI_RUNTIME_WAIT_SEC}" \
    && wait_for_http "http://localhost:8087/actuator/health" "${OPENAPI_RUNTIME_WAIT_SEC}" \
    && wait_for_http "http://localhost:8089/actuator/health" "${OPENAPI_RUNTIME_WAIT_SEC}" \
    && wait_for_http "http://localhost:8091/actuator/health" "${OPENAPI_RUNTIME_WAIT_SEC}"
}

curl_http_code_with_retry() {
  local url="$1"
  local retries="$2"
  local sleep_sec="$3"
  local code="000"
  local attempt
  for ((attempt=1; attempt<=retries; attempt++)); do
    code="$(curl -sS -o /tmp/openapi-smoke-body.txt -w '%{http_code}' "$url" || echo 000)"
    if [[ "$code" != "000" ]]; then
      echo "$code"
      return 0
    fi
    sleep "$sleep_sec"
  done
  echo "$code"
}

results=()
results+=("$(run_case openapi-lint python3 scripts/lint_openapi.py)")
results+=("$(run_case contract-tests mvn -pl tests/contract-tests -am test -DskipITs)")

if [[ "$RUNTIME" == "1" ]]; then
  runtime_log="/tmp/openapi-smoke-runtime.log"
  runtime_status="PASS"
  {
    set +e
    if ! ensure_runtime_services; then
      echo "[FAIL] runtime-bootstrap => unable to make runtime endpoints reachable within ${OPENAPI_RUNTIME_WAIT_SEC}s per endpoint"
      echo "[INFO] bootstrap-log => $RUNTIME_BOOTSTRAP_LOG"
      runtime_status="FAIL"
    fi
    checks=(
      "wagering-ticket-query|http://localhost:8081/api/v1/wagering/tickets?requestId=req-smoke-not-found|404"
      "wagering-trace-bad-request|http://localhost:8081/api/v1/wagering/tickets/trace|400"
      "wallet-health|http://localhost:8085/actuator/health|200"
      "event-race-lookup|http://localhost:8083/api/v1/races/00000000-0000-0000-0000-000000000001|200,404"
      "pool-health|http://localhost:8082/actuator/health|200"
      "settlement-by-bet|http://localhost:8084/api/v1/settlements/bets/bet-smoke-not-found|200,404"
      "orchestrator-health|http://localhost:8087/actuator/health|200"
      "notification-health|http://localhost:8089/actuator/health|200"
      "online-sale-health|http://localhost:8091/actuator/health|200"
      "online-sale-get-bet-invalid-id|http://localhost:8091/api/v1/online-sales/bets/not-a-uuid|400"
    )
    for item in "${checks[@]}"; do
      IFS='|' read -r name url allowed <<<"$item"
      code="$(curl_http_code_with_retry "$url" "$OPENAPI_RUNTIME_CHECK_RETRIES" "$OPENAPI_RUNTIME_CHECK_RETRY_SLEEP_SEC")"
      ok=0
      IFS=',' read -ra expected_codes <<<"$allowed"
      for expected in "${expected_codes[@]}"; do
        if [[ "$code" == "$expected" ]]; then
          ok=1
          break
        fi
      done
      if [[ "$ok" == "1" ]]; then
        echo "[PASS] $name => HTTP $code"
      else
        echo "[FAIL] $name => HTTP $code expected [$allowed]"
        runtime_status="FAIL"
      fi
    done
  } >"$runtime_log" 2>&1
  if [[ "$runtime_status" == "PASS" ]]; then
    results+=("{\"name\":\"runtime-smoke\",\"status\":\"PASS\",\"log\":\"$runtime_log\"}")
  else
    results+=("{\"name\":\"runtime-smoke\",\"status\":\"FAIL\",\"log\":\"$runtime_log\"}")
  fi
fi

python3 - "$OUTPUT_JSON" "$MODE" "${results[@]}" <<'PY'
import json
import sys
from datetime import datetime, timezone

output = sys.argv[1]
mode = sys.argv[2]
cases = [json.loads(item) for item in sys.argv[3:]]
failed = [c for c in cases if c["status"] != "PASS"]
doc = {
    "generatedAt": datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"),
    "mode": mode,
    "status": "PASS" if not failed else ("FAIL" if mode == "strict" else "WARN"),
    "failedCount": len(failed),
    "cases": cases,
}
with open(output, "w", encoding="utf-8") as fh:
    json.dump(doc, fh, indent=2)
print(json.dumps(doc, indent=2))
PY

echo "[INFO] openapi smoke summary: $OUTPUT_JSON"

if [[ "$MODE" == "strict" ]]; then
  python3 - "$OUTPUT_JSON" <<'PY'
import json,sys
doc=json.load(open(sys.argv[1], "r", encoding="utf-8"))
raise SystemExit(0 if doc.get("status")=="PASS" else 1)
PY
fi
