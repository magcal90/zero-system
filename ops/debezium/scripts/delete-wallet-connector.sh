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

if STATUS_CODE="$(curl -s -o /dev/null -w '%{http_code}' -X DELETE "${CONNECT_URL}/connectors/${CONNECTOR_NAME}")"; then
  :
else
  STATUS_CODE="$(docker compose -f "${ROOT_DIR}/docker-compose.yml" exec -T connect \
    curl -s -o /dev/null -w '%{http_code}' -X DELETE "http://localhost:8083/connectors/${CONNECTOR_NAME}")"
fi

if [[ "${STATUS_CODE}" == "204" || "${STATUS_CODE}" == "200" ]]; then
  echo "Connector ${CONNECTOR_NAME} deleted."
elif [[ "${STATUS_CODE}" == "404" ]]; then
  echo "Connector ${CONNECTOR_NAME} does not exist."
else
  echo "Failed to delete connector ${CONNECTOR_NAME}. HTTP ${STATUS_CODE}" >&2
  exit 1
fi
