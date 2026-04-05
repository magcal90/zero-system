#!/usr/bin/env bash
set -euo pipefail

usage() {
  cat <<'USAGE'
Usage: run_with_retry.sh <max_attempts> <sleep_seconds> <command> [args...]
USAGE
}

if (( $# < 3 )); then
  usage >&2
  exit 1
fi

MAX_ATTEMPTS="$1"
SLEEP_SECONDS="$2"
shift 2

if ! [[ "$MAX_ATTEMPTS" =~ ^[0-9]+$ ]] || ! [[ "$SLEEP_SECONDS" =~ ^[0-9]+$ ]]; then
  echo "[run-with-retry][FAIL] max_attempts and sleep_seconds must be integers" >&2
  exit 1
fi

attempt=1
while (( attempt <= MAX_ATTEMPTS )); do
  echo "[run-with-retry] attempt ${attempt}/${MAX_ATTEMPTS}: $*"
  if "$@"; then
    echo "[run-with-retry][PASS] command succeeded"
    exit 0
  fi

  if (( attempt == MAX_ATTEMPTS )); then
    echo "[run-with-retry][FAIL] command failed after ${MAX_ATTEMPTS} attempts" >&2
    exit 1
  fi

  sleep "$SLEEP_SECONDS"
  attempt=$((attempt + 1))
done
