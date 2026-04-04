#!/usr/bin/env bash
set -euo pipefail

if command -v rg >/dev/null 2>&1; then
  ignored_java_files="$(git ls-files --others -i --exclude-standard | rg '/src/(main|test)/java/.+\.java$' || true)"
else
  ignored_java_files="$(git ls-files --others -i --exclude-standard | grep -E '/src/(main|test)/java/.+\.java$' || true)"
fi

if [[ -z "${ignored_java_files}" ]]; then
  echo "[arch-gate] ignored-java-source check PASS"
  exit 0
fi

echo "[arch-gate] ignored-java-source check FAIL"
echo "The following ignored Java source files exist locally and will not be present in CI checkouts:"
echo "${ignored_java_files}"
echo "Move these files out of ignored paths (for example avoid package segment 'out') or update .gitignore intentionally."
exit 1
