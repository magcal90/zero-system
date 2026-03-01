#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
CONNECT_URL="${CONNECT_URL:-http://localhost:8083}"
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

if curl -fsS "${CONNECT_URL}/connectors/${CONNECTOR_NAME}" >/dev/null; then
  echo "Connector ${CONNECTOR_NAME} already exists. Updating config."
  "${SCRIPT_DIR}/update-wallet-connector.sh"
  exit 0
fi

curl -fsS -X POST \
  -H 'Content-Type: application/json' \
  --data @"${CONNECTOR_FILE}" \
  "${CONNECT_URL}/connectors" >/dev/null

echo "Connector ${CONNECTOR_NAME} created."
