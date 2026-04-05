#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

MAX_ATTEMPTS="${CONNECTOR_REGISTER_MAX_ATTEMPTS:-3}"
RETRY_SLEEP_SEC="${CONNECTOR_REGISTER_RETRY_SLEEP_SEC:-5}"
MANIFEST_PATH="${CONNECTOR_MANIFEST_PATH:-ops/debezium/connectors/manifest.yaml}"
MODE="${CONNECTOR_MANIFEST_MODE:-int001}"

if [[ ! -f "$MANIFEST_PATH" ]]; then
  echo "[register-connectors][FAIL] manifest not found: $MANIFEST_PATH" >&2
  exit 1
fi

mapfile -t ACTIVE_CONNECTORS < <(python3 - "$MANIFEST_PATH" "$MODE" <<'PY'
import sys
from pathlib import Path

manifest = Path(sys.argv[1])
mode = sys.argv[2]
flag = 'activeInInt001' if mode == 'int001' else 'activeInLocalRuntime'

items = []
current = None
for raw in manifest.read_text(encoding='utf-8').splitlines():
    line = raw.rstrip('\n')
    stripped = line.strip()
    if not stripped or stripped.startswith('#'):
        continue
    if stripped.startswith('- service:'):
        current = {}
        items.append(current)
        current['service'] = stripped.split(':', 1)[1].strip()
        continue
    if current is None:
        continue
    if line.startswith('    ') and ':' in stripped:
        k, v = stripped.split(':', 1)
        current[k.strip()] = v.strip()

for item in items:
    if item.get(flag, 'false').lower() == 'true':
        connector = item.get('connectorFile', '').strip()
        if connector and connector.lower() != 'null':
            print(connector)
PY
)

if (( ${#ACTIVE_CONNECTORS[@]} == 0 )); then
  echo "[register-connectors] no active connectors for mode=${MODE}"
  exit 0
fi

for connector_file in "${ACTIVE_CONNECTORS[@]}"; do
  echo "[register-connectors] connector file: ${connector_file}"
  ./scripts/run_with_retry.sh "$MAX_ATTEMPTS" "$RETRY_SLEEP_SEC" \
    env CONNECTOR_FILE="$connector_file" ./ops/debezium/scripts/register-wallet-connector.sh
  ./scripts/run_with_retry.sh "$MAX_ATTEMPTS" "$RETRY_SLEEP_SEC" \
    env CONNECTOR_FILE="$connector_file" ./ops/debezium/scripts/status-wallet-connector.sh >/dev/null
  echo "[register-connectors][PASS] ${connector_file}"
done
