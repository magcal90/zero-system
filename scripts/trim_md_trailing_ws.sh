#!/usr/bin/env bash
set -euo pipefail

usage() {
  cat <<'EOF'
Usage:
  scripts/trim_md_trailing_ws.sh --check [--preserve-md-breaks] <files...>
  scripts/trim_md_trailing_ws.sh --fix   [--preserve-md-breaks] <files...>

Examples:
  scripts/trim_md_trailing_ws.sh --check docs/**/*.md
  git ls-files '*.md' | xargs scripts/trim_md_trailing_ws.sh --fix
  git ls-files '*.md' | xargs scripts/trim_md_trailing_ws.sh --fix --preserve-md-breaks
EOF
}

MODE=""
PRESERVE_MD_BREAKS="false"

while [[ $# -gt 0 ]]; do
  case "$1" in
    --check) MODE="check"; shift ;;
    --fix) MODE="fix"; shift ;;
    --preserve-md-breaks) PRESERVE_MD_BREAKS="true"; shift ;;
    -h|--help) usage; exit 0 ;;
    --) shift; break ;;
    *) break ;;
  esac
done

if [[ -z "$MODE" ]]; then
  echo "Error: must specify --check or --fix"
  usage
  exit 1
fi

if [[ $# -eq 0 ]]; then
  echo "Error: no files provided"
  usage
  exit 1
fi

status=0

for f in "$@"; do
  [[ -f "$f" ]] || continue

  if [[ "$MODE" == "check" ]]; then
    if grep -nE '[[:space:]]+$' "$f" >/dev/null; then
      echo "TRAILING WS: $f"
      grep -nE '[[:space:]]+$' "$f" || true
      status=1
    fi
  else
    if [[ "$PRESERVE_MD_BREAKS" == "true" ]]; then
      perl -pi -e 's/[ \t]+$// unless /  $/' "$f"
    else
      perl -pi -e 's/[ \t]+$//' "$f"
    fi
  fi
done

exit "$status"