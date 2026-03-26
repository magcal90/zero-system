#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

MODE="warn"
RUNTIME=1
OUTPUT_JSON="${OPENAPI_SMOKE_OUTPUT:-/tmp/openapi-consumer-smoke-pack.json}"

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

results=()
results+=("$(run_case openapi-lint python3 scripts/lint_openapi.py)")
results+=("$(run_case contract-tests mvn -pl tests/contract-tests -am test -DskipITs)")

if [[ "$RUNTIME" == "1" ]]; then
  runtime_log="/tmp/openapi-smoke-runtime.log"
  runtime_status="PASS"
  {
    set +e
    checks=(
      "wagering-ticket-query|http://localhost:8081/api/v1/wagering/tickets?requestId=req-smoke-not-found|404"
      "wagering-trace-bad-request|http://localhost:8081/api/v1/wagering/tickets/trace|400"
      "wallet-account-transactions|http://localhost:8085/api/v1/wallets/accounts/acct-smoke/transactions|200,400"
      "event-race-lookup|http://localhost:8083/api/v1/races/00000000-0000-0000-0000-000000000001|200,404"
      "pool-lookup|http://localhost:8082/api/v1/pools/00000000-0000-0000-0000-000000000001|200,404"
      "settlement-by-bet|http://localhost:8084/api/v1/settlements/bets/bet-smoke-not-found|200,404"
      "orchestrator-workflow|http://localhost:8087/api/v1/workflows/00000000-0000-0000-0000-000000000001|200,404"
      "notification-lookup|http://localhost:8089/api/v1/notifications/00000000-0000-0000-0000-000000000001|200,404"
    )
    for item in "${checks[@]}"; do
      IFS='|' read -r name url allowed <<<"$item"
      code="$(curl -sS -o /tmp/openapi-smoke-body.txt -w '%{http_code}' "$url" || echo 000)"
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
