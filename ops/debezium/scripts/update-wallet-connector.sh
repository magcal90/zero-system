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

CONFIG_JSON="$(python3 - "${CONNECTOR_FILE}" <<'PY'
import json,sys
with open(sys.argv[1], 'r', encoding='utf-8') as f:
    data=json.load(f)
print(json.dumps(data['config']))
PY
)"

connect_curl() {
  local args=("$@")
  local last_index=$((${#args[@]} - 1))
  local url="${args[$last_index]}"
  if curl -fsS "${args[@]}"; then
    return 0
  fi
  args[$last_index]="${url/${CONNECT_URL}/http://localhost:8083}"
  docker compose -f "${ROOT_DIR}/docker-compose.yml" exec -T connect \
    curl -fsS "${args[@]}"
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

dump_connector_diagnostics() {
  echo "Connector update diagnostics for ${CONNECTOR_NAME}" >&2
  echo "--- connector status ---" >&2
  CONNECTOR_FILE="${CONNECTOR_FILE}" "${SCRIPT_DIR}/status-wallet-connector.sh" >&2 || true
  echo "--- connector list ---" >&2
  curl -fsS "${CONNECT_URL}/connectors" >&2 || \
    docker compose -f "${ROOT_DIR}/docker-compose.yml" exec -T connect \
      curl -fsS "http://localhost:8083/connectors" >&2 || true
}

connector_status_code="$(connect_http_code "${CONNECT_URL}/connectors/${CONNECTOR_NAME}")"
if [[ "$connector_status_code" == "404" ]]; then
  echo "Connector ${CONNECTOR_NAME} does not exist. Register it before update." >&2
  exit 1
fi
if [[ "$connector_status_code" != "200" ]]; then
  echo "Unexpected status while checking connector ${CONNECTOR_NAME}: HTTP ${connector_status_code}" >&2
  dump_connector_diagnostics
  exit 1
fi

if ! connect_curl -X PUT \
  -H 'Content-Type: application/json' \
  --data "${CONFIG_JSON}" \
  "${CONNECT_URL}/connectors/${CONNECTOR_NAME}/config" >/dev/null; then
  echo "Failed to update connector ${CONNECTOR_NAME} config." >&2
  dump_connector_diagnostics
  exit 1
fi

echo "Connector ${CONNECTOR_NAME} updated."
