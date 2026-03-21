#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

INTERVAL_SECONDS="${INTERVAL_SECONDS:-8}"
ONCE_MODE=0
INT001_MODE=0

usage() {
  cat <<'EOF'
Usage: scripts/mvp_presentation_view.sh [--once] [--int001] [--interval <seconds>]

Options:
  --once              Run one snapshot and exit.
  --int001            Use INT-001 focused checks.
  --interval <sec>    Refresh interval (default: 8).
EOF
}

while [[ $# -gt 0 ]]; do
  case "$1" in
    --once)
      ONCE_MODE=1
      shift
      ;;
    --int001)
      INT001_MODE=1
      shift
      ;;
    --interval)
      [[ $# -lt 2 ]] && { usage; exit 1; }
      INTERVAL_SECONDS="$2"
      shift 2
      ;;
    -h|--help)
      usage
      exit 0
      ;;
    *)
      usage
      exit 1
      ;;
  esac
done

if ! [[ "$INTERVAL_SECONDS" =~ ^[0-9]+$ ]] || [[ "$INTERVAL_SECONDS" -le 0 ]]; then
  printf 'Invalid interval: %s\n' "$INTERVAL_SECONDS" >&2
  exit 1
fi

if docker compose version >/dev/null 2>&1; then
  DOCKER_COMPOSE=(docker compose)
elif command -v docker-compose >/dev/null 2>&1; then
  DOCKER_COMPOSE=(docker-compose)
else
  printf 'Missing required command: docker compose or docker-compose\n' >&2
  exit 1
fi

compose() {
  "${DOCKER_COMPOSE[@]}" "$@"
}

section() {
  printf '\n%s\n' "============================================================"
  printf '%s\n' "$1"
  printf '%s\n' "============================================================"
}

render_snapshot() {
  clear || true
  printf 'Zero MVP Presentation View  |  %s\n' "$(date -u '+%Y-%m-%d %H:%M:%S UTC')"
  printf 'Endpoints: Kafka UI http://localhost:8088 | Connect http://localhost:18083/connectors\n'
  printf 'Hint: keep this terminal visible while running MVP scripts in another terminal.\n'

  section "Container Status"
  compose ps || true

  section "Kafka / Connector Snapshot"
  if [[ "$INT001_MODE" -eq 1 ]]; then
    MAX_MESSAGES=1 ./scripts/check_event_pipeline.sh --int001 || true
  else
    MAX_MESSAGES=1 ./scripts/check_event_pipeline.sh || true
  fi

  section "Database Snapshot"
  if [[ "$INT001_MODE" -eq 1 ]]; then
    ./scripts/db_debugger.sh --int001 || true
  else
    ./scripts/db_debugger.sh || true
  fi
}

if [[ "$ONCE_MODE" -eq 1 ]]; then
  render_snapshot
  exit 0
fi

while true; do
  render_snapshot
  sleep "$INTERVAL_SECONDS"
done

