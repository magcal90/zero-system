#!/usr/bin/env bash
set -euo pipefail

ONLINE_SALE_BASE_URL="${ONLINE_SALE_BASE_URL:-http://localhost:8091}"
WAGERING_BASE_URL="${WAGERING_BASE_URL:-http://localhost:8081}"
SETTLEMENT_BASE_URL="${SETTLEMENT_BASE_URL:-http://localhost:8084}"
OUT_FILE="${ONLINE_SALE_TRACE_OUT:-/tmp/online-sale-trace-smoke.json}"
REQUEST_ID="${ONLINE_SALE_TRACE_REQUEST_ID:-sale-smoke-$(date +%s)}"
USE_COMPOSE_EXEC="${ONLINE_SALE_TRACE_USE_COMPOSE_EXEC:-false}"
MAX_RETRIES="${ONLINE_SALE_TRACE_MAX_RETRIES:-6}"
RETRY_SLEEP_SEC="${ONLINE_SALE_TRACE_RETRY_SLEEP_SEC:-2}"
REQUIRE_DOWNSTREAM="${ONLINE_SALE_TRACE_REQUIRE_DOWNSTREAM:-false}"

compose() {
  if docker compose version >/dev/null 2>&1; then
    docker compose "$@"
  elif command -v docker-compose >/dev/null 2>&1; then
    docker-compose "$@"
  else
    return 127
  fi
}

curl_cmd() {
  if [[ "${USE_COMPOSE_EXEC,,}" == "true" ]]; then
    compose exec -T connect curl "$@"
  else
    curl "$@"
  fi
}

fetch_with_retry() {
  local url="$1"
  local output_file="$2"
  local retries="$3"
  local sleep_sec="$4"
  local expected_code="${5:-200}"
  local attempt
  local code
  local start_ts
  local end_ts
  start_ts="$(date +%s)"
  for ((attempt=1; attempt<=retries; attempt++)); do
    code="$(
      curl_cmd -sS --max-time 20 -o "$output_file" -w '%{http_code}' "$url" || true
    )"
    if [[ "$code" == "$expected_code" ]]; then
      end_ts="$(date +%s)"
      printf '%s|%s|%s|%s\n' "$code" "$attempt" "$((end_ts - start_ts))" "true"
      return 0
    fi
    if (( attempt < retries )); then
      sleep "$sleep_sec"
    fi
  done
  end_ts="$(date +%s)"
  printf '%s|%s|%s|%s\n' "${code:-000}" "$retries" "$((end_ts - start_ts))" "false"
  return 0
}

if [[ "${USE_COMPOSE_EXEC,,}" == "true" ]]; then
  if [[ "$ONLINE_SALE_BASE_URL" == "http://localhost:8091" ]]; then
    ONLINE_SALE_BASE_URL="http://online-sale-service:8080"
  fi
  if [[ "$WAGERING_BASE_URL" == "http://localhost:8081" ]]; then
    WAGERING_BASE_URL="http://wagering-service:8080"
  fi
  if [[ "$SETTLEMENT_BASE_URL" == "http://localhost:8084" ]]; then
    SETTLEMENT_BASE_URL="http://settlement-service:8080"
  fi
fi

if [[ "${USE_COMPOSE_EXEC,,}" != "true" ]]; then
  if ! curl -fsS --max-time 2 "${ONLINE_SALE_BASE_URL}/actuator/health" >/dev/null 2>&1; then
    if compose ps connect >/dev/null 2>&1; then
      USE_COMPOSE_EXEC="true"
      if [[ "$ONLINE_SALE_BASE_URL" == "http://localhost:8091" ]]; then
        ONLINE_SALE_BASE_URL="http://online-sale-service:8080"
      fi
      if [[ "$WAGERING_BASE_URL" == "http://localhost:8081" ]]; then
        WAGERING_BASE_URL="http://wagering-service:8080"
      fi
      if [[ "$SETTLEMENT_BASE_URL" == "http://localhost:8084" ]]; then
        SETTLEMENT_BASE_URL="http://settlement-service:8080"
      fi
      echo "[online-sale-trace-smoke] localhost probe failed, using compose-network mode via connect service"
    fi
  fi
fi

echo "[online-sale-trace-smoke] requestId=${REQUEST_ID}"

post_body=$(cat <<JSON
{
  "customerId": "acct-smoke-1",
  "meetingId": "SHA-TIN-2026-04-23",
  "raceNo": 3,
  "betType": "WIN",
  "amount": 12.30,
  "currency": "HKD",
  "selections": [7]
}
JSON
)

online_sale_resp="$(mktemp)"
wagering_resp="$(mktemp)"
settlement_resp="$(mktemp)"

cleanup() {
  rm -f "$online_sale_resp" "$wagering_resp" "$settlement_resp"
}
trap cleanup EXIT

curl_cmd -fsS --max-time 20 \
  -H "Content-Type: application/json" \
  -H "X-Request-Id: ${REQUEST_ID}" \
  -d "$post_body" \
  "${ONLINE_SALE_BASE_URL}/api/v1/online-sales/bets" > "$online_sale_resp"

curl_cmd -fsS --max-time 20 \
  "${ONLINE_SALE_BASE_URL}/api/v1/online-sales/traces/${REQUEST_ID}" >> "$online_sale_resp"

wagering_probe="$(fetch_with_retry "${WAGERING_BASE_URL}/api/v1/wagering/tickets?requestId=${REQUEST_ID}" "$wagering_resp" "$MAX_RETRIES" "$RETRY_SLEEP_SEC" "200")"
wagering_status_code="${wagering_probe%%|*}"
rest="${wagering_probe#*|}"
wagering_attempts="${rest%%|*}"
rest="${rest#*|}"
wagering_elapsed_seconds="${rest%%|*}"
wagering_converged="${rest##*|}"

settlement_probe="$(fetch_with_retry "${SETTLEMENT_BASE_URL}/api/v1/settlements/requests/${REQUEST_ID}" "$settlement_resp" "$MAX_RETRIES" "$RETRY_SLEEP_SEC" "200")"
settlement_status_code="${settlement_probe%%|*}"
rest="${settlement_probe#*|}"
settlement_attempts="${rest%%|*}"
rest="${rest#*|}"
settlement_elapsed_seconds="${rest%%|*}"
settlement_converged="${rest##*|}"

python3 - <<'PY' "$online_sale_resp" "$wagering_resp" "$wagering_status_code" "$wagering_attempts" "$wagering_elapsed_seconds" "$wagering_converged" "$REQUEST_ID" "$settlement_resp" "$settlement_status_code" "$settlement_attempts" "$settlement_elapsed_seconds" "$settlement_converged" "$REQUIRE_DOWNSTREAM" "$OUT_FILE"
import json
import sys

(
    online_sale_path,
    wagering_path,
    wagering_status_code,
    wagering_attempts,
    wagering_elapsed_seconds,
    wagering_converged,
    request_id,
    settlement_path,
    settlement_status_code,
    settlement_attempts,
    settlement_elapsed_seconds,
    settlement_converged,
    require_downstream,
    out_file,
) = sys.argv[1:]

with open(online_sale_path, "r", encoding="utf-8") as f:
    # first line POST response, second line trace response (concatenated JSON objects)
    raw = f.read().strip()

decoder = json.JSONDecoder()
first_obj, idx = decoder.raw_decode(raw)
second_obj, _ = decoder.raw_decode(raw[idx:].lstrip())

wagering = None
if wagering_status_code == "200":
    with open(wagering_path, "r", encoding="utf-8") as f:
        wagering = json.load(f)
else:
    wagering = {"status": "PENDING", "httpStatus": wagering_status_code or "000"}

bet_id = None
if isinstance(wagering, dict):
    if "bets" in wagering and wagering["bets"]:
        bet_id = wagering["bets"][0].get("betId")
    elif "betId" in wagering:
        bet_id = wagering.get("betId")

settlement_status = "UNKNOWN"
settlement_body = None
if settlement_status_code == "200":
    with open(settlement_path, "r", encoding="utf-8") as f:
        settlement_body = json.load(f)
    settlement_status = "PASS"
else:
    settlement_status = f"PENDING:HTTP_{settlement_status_code or '000'}"

summary = {
    "status": "PASS",
    "requestId": request_id,
    "onlineSalePost": first_obj,
    "onlineSaleTrace": second_obj,
    "wageringTrace": wagering,
    "wageringTraceConverged": wagering_converged == "true",
    "wageringTraceAttempts": int(wagering_attempts),
    "wageringTraceElapsedSeconds": int(wagering_elapsed_seconds),
    "derivedBetId": bet_id,
    "settlementRequestTraceStatus": settlement_status,
    "settlementRequestTrace": settlement_body,
    "settlementRequestTraceConverged": settlement_converged == "true",
    "settlementRequestTraceAttempts": int(settlement_attempts),
    "settlementRequestTraceElapsedSeconds": int(settlement_elapsed_seconds),
}

if first_obj.get("requestId") != request_id:
    summary["status"] = "FAIL"
if second_obj.get("requestId") != request_id:
    summary["status"] = "FAIL"
if first_obj.get("correlationId") != request_id:
    summary["status"] = "FAIL"
if second_obj.get("correlationId") != request_id:
    summary["status"] = "FAIL"
if require_downstream.lower() == "true":
    if not summary["wageringTraceConverged"] or not summary["settlementRequestTraceConverged"]:
        summary["status"] = "FAIL"
        summary["downstreamRequirement"] = "FAILED"
    else:
        summary["downstreamRequirement"] = "PASSED"
else:
    summary["downstreamRequirement"] = "OPTIONAL"

with open(out_file, "w", encoding="utf-8") as f:
    json.dump(summary, f, indent=2)

if summary["status"] != "PASS":
    raise SystemExit(1)
PY

echo "[online-sale-trace-smoke] summary=${OUT_FILE}"
