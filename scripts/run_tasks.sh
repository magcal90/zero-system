#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

PROMPT_FILE="docs/ai/codex-continuous-slice-runner-prompt.md"
RUNNER_CONTEXT=".codex/autonomous-runner.md"

usage() {
  cat <<'EOF'
Usage:
  scripts/run_tasks.sh [tasks/NNN-name.md]

Behavior:
  - Runs all task files in tasks/ if no task path is provided
  - Invokes Codex once per task with the repository bootstrap context
  - Runs docs verification and contract tests after each task

Environment:
  CODEX_BIN     Override the codex executable (default: codex)
  CODEX_ARGS    Extra arguments passed to codex
  SKIP_VERIFY=1 Skip post-task verification
EOF
}

require_file() {
  local path="$1"
  if [[ ! -f "$path" ]]; then
    printf 'Missing required file: %s\n' "$path" >&2
    exit 1
  fi
}

run_verification() {
  if [[ "${SKIP_VERIFY:-0}" == "1" ]]; then
    printf 'Skipping verification because SKIP_VERIFY=1\n'
    return 0
  fi

  tools/verify-docs.sh
  scripts/run_contract_tests.sh
}

build_prompt() {
  local task_file="$1"
  cat <<EOF
Read README_AI.md, AGENTS.md, CONTRIBUTING.md, docs/PROMPTS.md, .codex/bootstrap.md, $RUNNER_CONTEXT, and $PROMPT_FILE.

Execute only this task: $task_file

Before editing:
- restate the task
- confirm scope boundaries
- list likely files to change

After editing:
- summarize the change
- report tests and verification run
- report remaining risks
EOF
}

main() {
  local codex_bin="${CODEX_BIN:-codex}"
  local -a codex_args=()
  local -a tasks=()

  require_file "README_AI.md"
  require_file "AGENTS.md"
  require_file "CONTRIBUTING.md"
  require_file "$PROMPT_FILE"
  require_file "$RUNNER_CONTEXT"

  if [[ "${1:-}" == "-h" || "${1:-}" == "--help" ]]; then
    usage
    exit 0
  fi

  if [[ $# -gt 0 ]]; then
    tasks=("$1")
  else
    mapfile -t tasks < <(find tasks -maxdepth 1 -type f -name '[0-9][0-9][0-9]-*.md' | sort)
  fi

  if [[ ${#tasks[@]} -eq 0 ]]; then
    printf 'No task files found.\n' >&2
    exit 1
  fi

  if [[ -n "${CODEX_ARGS:-}" ]]; then
    # shellcheck disable=SC2206
    codex_args=(${CODEX_ARGS})
  fi

  for task_file in "${tasks[@]}"; do
    require_file "$task_file"
    printf '\n=== Running task: %s ===\n' "$task_file"
    "$codex_bin" "${codex_args[@]}" "$(build_prompt "$task_file")"
    run_verification
  done
}

main "$@"
