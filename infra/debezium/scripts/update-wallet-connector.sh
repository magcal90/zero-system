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

connect_curl -X PUT \
  -H 'Content-Type: application/json' \
  --data "${CONFIG_JSON}" \
  "${CONNECT_URL}/connectors/${CONNECTOR_NAME}/config" >/dev/null

echo "Connector ${CONNECTOR_NAME} updated."
