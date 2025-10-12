#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

print_section() {
  printf '\n=== %s ===\n\n' "$1"
}

print_section 'AGENTS'
cat AGENTS.md

print_section 'CONTRIBUTING'
cat CONTRIBUTING.md

print_section 'PROMPTS'
cat docs/PROMPTS.md

# Replace codex-cli with the command you use to launch the Codex session.
# exec codex-cli "$@"
exec codex --full-auto --model 'gpt-5-codex' resume  0199d422-4151-72f3-884f-f3dc948dee72

