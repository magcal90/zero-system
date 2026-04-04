#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd "${SCRIPT_DIR}/../../.." && pwd)"
CONNECT_URL="${CONNECT_URL:-http://localhost:18083}"
CONNECTOR_FILE="${CONNECTOR_FILE:-${SCRIPT_DIR}/../connectors/wallet-outbox.json}"

if [[ ! -f "${CONNECTOR_FILE}" ]]; then
  echo "Connector file not found: ${CONNECTOR_FILE}" >&2
  exit 1
fi

CONNECTOR_NAME="$(python3 - "${CONNECTOR_FILE}" <<'PY'
import json,sys
with open(sys.argv[1], 'r', encoding='utf-8') as f:
    data=json.load(f)
print(data['name'])
PY
)"

connect_status_json() {
  local url="$1"
  curl -fsS "$url" 2>/dev/null
}

connect_http_code() {
  local url="$1"
  if code="$(curl -sS -o /dev/null -w '%{http_code}' "$url" 2>/dev/null)"; then
    printf '%s' "$code"
    return 0
  fi
  docker compose -f "${ROOT_DIR}/docker-compose.yml" exec -T connect \
    curl -sS -o /dev/null -w '%{http_code}' "${url/${CONNECT_URL}/http://localhost:8083}"
}

status_code="$(connect_http_code "${CONNECT_URL}/connectors/${CONNECTOR_NAME}/status")"
if [[ "$status_code" == "404" ]]; then
  echo "Connector ${CONNECTOR_NAME} does not exist (HTTP 404)." >&2
  exit 1
fi
if [[ "$status_code" != "200" ]]; then
  echo "Failed to get connector status for ${CONNECTOR_NAME}: HTTP ${status_code}" >&2
  exit 1
fi

if json="$(connect_status_json "${CONNECT_URL}/connectors/${CONNECTOR_NAME}/status")"; then
  printf '%s\n' "$json" | python3 -m json.tool
  exit 0
fi

docker compose -f "${ROOT_DIR}/docker-compose.yml" exec -T connect \
  curl -fsS "http://localhost:8083/connectors/${CONNECTOR_NAME}/status" 2>/dev/null | python3 -m json.tool
