#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

ALLOWLIST=(
  "scripts/run_notification_runtime_proof.sh"
  "scripts/run_runtime_chaos_pack.sh"
)

is_allowlisted() {
  local path="$1"
  local item
  for item in "${ALLOWLIST[@]}"; do
    if [[ "$path" == "$item" ]]; then
      return 0
    fi
  done
  return 1
}

status=0

while IFS= read -r file; do
  is_allowlisted "$file" && continue
  if rg -n "kafka-console-producer\.sh.*zero\.settlement\.evt\.v1|eventType\"?:\"?betting\.settlement\.completed\.v1|totalPayout\":?[0-9]" "$file" >/dev/null; then
    echo "[NO-SYNTH-SETTLEMENT][FAIL] potential synthetic settlement fixture detected: $file" >&2
    status=1
  fi
done < <(rg --files scripts -g '*.sh')

if [[ "$status" -ne 0 ]]; then
  echo "[NO-SYNTH-SETTLEMENT][FAIL] synthetic settlement fixture usage is blocked in runtime proof paths." >&2
  exit 1
fi

echo "[NO-SYNTH-SETTLEMENT][PASS] no synthetic settlement fixtures detected outside allowlist"
