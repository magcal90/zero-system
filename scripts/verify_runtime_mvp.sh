#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

RUN_HAPPY_PATH=1
RUN_PIPELINE=1
RUN_DEBUG=1
RUN_RECONCILE=1
RUN_SLO=1

usage() {
  cat <<'EOF'
Usage: ./scripts/verify_runtime_mvp.sh [options]

Runs the bounded local runtime/dev MVP verification flow for the INT-001 stack.

Default steps:
  1. ./scripts/run_int001_happy_path.sh
  2. ./scripts/check_event_pipeline.sh --int001
  3. ./scripts/debug_system.sh --int001
  4. ./scripts/reconcile_pool_requested_sagas.sh --int001
  5. ./scripts/check_runtime_slo.sh --int001 --skip-pipeline

Options:
  --skip-happy-path   Reuse the current local stack and artifacts
  --skip-pipeline     Skip strict Kafka/DLQ verification
  --skip-debug        Skip database + artifact diagnostics
  --skip-reconcile    Skip stale POOL_REQUESTED reconciliation report
  --skip-slo          Skip runtime SLO baseline enforcement
  --help              Show this help
EOF
}

while [[ $# -gt 0 ]]; do
  case "$1" in
    --skip-happy-path)
      RUN_HAPPY_PATH=0
      shift
      ;;
    --skip-pipeline)
      RUN_PIPELINE=0
      shift
      ;;
    --skip-debug)
      RUN_DEBUG=0
      shift
      ;;
    --skip-reconcile)
      RUN_RECONCILE=0
      shift
      ;;
    --skip-slo)
      RUN_SLO=0
      shift
      ;;
    --help|-h)
      usage
      exit 0
      ;;
    *)
      printf 'Unknown argument: %s\n' "$1" >&2
      usage >&2
      exit 1
      ;;
  esac
done

step() {
  printf '\n=== %s ===\n' "$1"
}

if [[ "$RUN_HAPPY_PATH" == "1" ]]; then
  step "INT-001 Happy Path"
  ./scripts/run_int001_happy_path.sh
fi

if [[ "$RUN_PIPELINE" == "1" ]]; then
  step "Kafka / DLQ Health"
  ./scripts/check_event_pipeline.sh --int001
fi

if [[ "$RUN_DEBUG" == "1" ]]; then
  step "Runtime Diagnostics"
  ./scripts/debug_system.sh --int001
fi

if [[ "$RUN_RECONCILE" == "1" ]]; then
  step "Stale Saga Reconciliation"
  ./scripts/reconcile_pool_requested_sagas.sh --int001
fi

if [[ "$RUN_SLO" == "1" ]]; then
  step "Runtime SLO Baseline"
  if [[ "$RUN_PIPELINE" == "1" ]]; then
    ./scripts/check_runtime_slo.sh --int001 --skip-pipeline
  else
    ./scripts/check_runtime_slo.sh --int001
  fi
fi

printf '\nRuntime/dev MVP verification completed.\n'
