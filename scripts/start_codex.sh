#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

print_section() {
  printf '\n=== %s ===\n\n' "$1"
}

print_section 'AI BOOTSTRAP'
cat README_AI.md

print_section 'AGENTS'
cat AGENTS.md

print_section 'CONTRIBUTING'
cat CONTRIBUTING.md

print_section 'PROMPTS'
cat docs/PROMPTS.md

print_section 'CODEX BOOTSTRAP'
cat .codex/bootstrap.md

exec codex "$@"
