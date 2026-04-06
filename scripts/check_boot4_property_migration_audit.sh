#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

if command -v rg >/dev/null 2>&1; then
  SEARCH_CMD="rg"
else
  SEARCH_CMD="grep"
fi

findings=0

check_key() {
  local old_key="$1"
  local guidance="$2"

  if [[ "$SEARCH_CMD" == "rg" ]]; then
    if rg -n --glob '**/application*.yml' --glob '**/application*.yaml' --glob '**/application*.properties' "$old_key" . >/tmp/boot4-prop-audit.out 2>/dev/null; then
      echo "[BOOT4-PROP-AUDIT][FAIL] legacy key detected: ${old_key}"
      echo "  guidance: ${guidance}"
      cat /tmp/boot4-prop-audit.out
      findings=1
    fi
  else
    if grep -R -nE --include='application*.yml' --include='application*.yaml' --include='application*.properties' "$old_key" . >/tmp/boot4-prop-audit.out 2>/dev/null; then
      echo "[BOOT4-PROP-AUDIT][FAIL] legacy key detected: ${old_key}"
      echo "  guidance: ${guidance}"
      cat /tmp/boot4-prop-audit.out
      findings=1
    fi
  fi
}

echo "=== Boot 4 Property Migration Audit ==="

# Known migrated/legacy keys relevant to this repository's prior upgrades.
check_key "spring\\.jackson\\.serialization\\.write-dates-as-timestamps" \
  "Use spring.jackson.datatype.datetime.write-dates-as-timestamps"

check_key "spring\\.config\\.use-legacy-processing" \
  "Remove legacy config processing flag under Boot 4"

check_key "management\\.metrics\\.export\\.simple\\.enabled" \
  "Verify metrics exporter configuration under current Boot 4 defaults"

if [[ "$findings" -ne 0 ]]; then
  exit 1
fi

echo "[BOOT4-PROP-AUDIT][PASS] no known legacy Boot property keys found in application config files"
