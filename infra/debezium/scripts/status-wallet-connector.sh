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

if curl -fsS "${CONNECT_URL}/connectors/${CONNECTOR_NAME}/status" | python3 -m json.tool; then
  exit 0
fi

docker compose -f "${ROOT_DIR}/docker-compose.yml" exec -T connect \
  curl -fsS "http://localhost:8083/connectors/${CONNECTOR_NAME}/status" | python3 -m json.tool
