#!/usr/bin/env bash

set -euo pipefail

rg_log() {
  local prefix="$1"
  shift
  printf '%s %s\n' "$prefix" "$*"
}

rg_log_code() {
  local prefix="$1"
  local level="$2"
  local code="$3"
  shift 3
  rg_log "$prefix" "[${level}][${code}] $*"
}

rg_info() {
  local prefix="$1"
  local code="$2"
  shift 2
  rg_log_code "$prefix" "INFO" "$code" "$*"
}

rg_retry() {
  local prefix="$1"
  local code="$2"
  shift 2
  rg_log_code "$prefix" "RETRY" "$code" "$*"
}

rg_error() {
  local prefix="$1"
  local code="$2"
  shift 2
  rg_log_code "$prefix" "ERROR" "$code" "$*"
}

rg_resolve_connector_name() {
  local connector_file="$1"
  python3 - "$connector_file" <<'PY'
import json
import sys
from pathlib import Path

data = json.loads(Path(sys.argv[1]).read_text(encoding="utf-8"))
print(data.get("name", ""))
PY
}

rg_fetch_connector_status() {
  local connect_url="$1"
  local connector_name="$2"
  local status_json=""
  if status_json="$(curl -fsS "${connect_url}/connectors/${connector_name}/status" 2>/dev/null)"; then
    printf '%s\n' "$status_json"
    return 0
  fi
  if status_json="$(docker compose exec -T connect curl -fsS "http://localhost:8083/connectors/${connector_name}/status" 2>/dev/null)"; then
    printf '%s\n' "$status_json"
    return 0
  fi
  return 1
}

rg_connector_state_code() {
  local status_json="$1"
  CONNECTOR_STATUS_JSON="$status_json" python3 - <<'PY'
import json
import os
import sys

data = json.loads(os.environ["CONNECTOR_STATUS_JSON"])
connector_state = data.get("connector", {}).get("state")
task_states = [task.get("state") for task in data.get("tasks", [])]
if connector_state == "RUNNING" and task_states and all(state == "RUNNING" for state in task_states):
    sys.exit(0)
if connector_state == "FAILED" or any(state == "FAILED" for state in task_states):
    sys.exit(2)
sys.exit(1)
PY
}

rg_restart_failed_connector_task() {
  local connect_url="$1"
  local connector_name="$2"
  if curl -fsS -X POST \
    "${connect_url}/connectors/${connector_name}/restart?includeTasks=true&onlyFailed=true" >/dev/null 2>&1; then
    return 0
  fi
  docker compose exec -T connect curl -fsS -X POST \
    "http://localhost:8083/connectors/${connector_name}/restart?includeTasks=true&onlyFailed=true" >/dev/null 2>&1 || true
}

rg_dump_connector_diagnostics() {
  local prefix="$1"
  local connect_url="$2"
  local connector_name="$3"
  local status_json="${4:-}"
  rg_info "$prefix" "CONNECTOR_DIAGNOSTICS" "Connector diagnostics for ${connector_name}"
  if [[ -n "$status_json" ]]; then
    printf '%s\n' "$status_json" >&2
  fi
  docker compose exec -T postgres psql -U postgres -d postgres -tAc \
    "select 'max=' || current_setting('max_connections') || ',active=' || count(*) from pg_stat_activity;" >&2 || true
  curl -fsS "${connect_url}/connectors" >&2 || true
}

rg_wait_for_connector_running() {
  local prefix="$1"
  local connect_url="$2"
  local connector_file="$3"
  local timeout_sec="$4"
  local connector_name
  local status_json=""
  local failed_restart_attempted=0
  local deadline
  local state_code=0

  connector_name="$(rg_resolve_connector_name "$connector_file")"
  deadline=$(( $(date +%s) + timeout_sec ))

  while (( "$(date +%s)" < deadline )); do
    if status_json="$(rg_fetch_connector_status "$connect_url" "$connector_name" 2>/dev/null)"; then
      state_code=0
      if ! rg_connector_state_code "$status_json"; then
        state_code=$?
      fi
      if [[ "$state_code" == "0" ]]; then
        printf '%s\n' "$status_json"
        return 0
      fi
      if [[ "$state_code" == "2" && "$failed_restart_attempted" == "0" ]]; then
        rg_retry "$prefix" "CONNECTOR_FAILED_TASK_RESTART" "Connector ${connector_name} has FAILED task state; attempting one restart"
        rg_restart_failed_connector_task "$connect_url" "$connector_name"
        failed_restart_attempted=1
      fi
    fi
    sleep 2
  done

  rg_dump_connector_diagnostics "$prefix" "$connect_url" "$connector_name" "$status_json"
  return 1
}

rg_wait_pre_connector_capacity() {
  local prefix="$1"
  local connect_url="$2"
  local timeout_sec="$3"
  local max_conn_usage_pct="$4"
  local max_running_tasks="$5"
  local deadline
  local usage_pct
  local running_tasks

  deadline=$(( $(date +%s) + timeout_sec ))

  while (( "$(date +%s)" < deadline )); do
    usage_pct="$(docker compose exec -T postgres psql -U postgres -d postgres -tAc \
      "with s as (select count(*)::float as active from pg_stat_activity),
            m as (select current_setting('max_connections')::float as max_conn)
       select ceil((s.active / nullif(m.max_conn, 0))::numeric * 100)::int from s, m;" 2>/dev/null | tr -d '[:space:]')"
    running_tasks="$(python3 - "$connect_url" <<'PY'
import json
import subprocess
import sys

connect_url = sys.argv[1]
try:
    connectors = json.loads(subprocess.check_output(
        ["curl", "-fsS", f"{connect_url}/connectors"], text=True
    ))
except Exception:
    print("")
    raise SystemExit(0)

count = 0
for name in connectors:
    try:
        status = json.loads(subprocess.check_output(
            ["curl", "-fsS", f"{connect_url}/connectors/{name}/status"], text=True
        ))
    except Exception:
        print("")
        raise SystemExit(0)
    for task in status.get("tasks", []):
        if task.get("state") == "RUNNING":
            count += 1
print(count)
PY
)"

    if [[ -n "$usage_pct" && -n "$running_tasks" ]] && \
       (( usage_pct <= max_conn_usage_pct )) && \
       (( running_tasks <= max_running_tasks )); then
      rg_info "$prefix" "PRE_CONNECTOR_CAPACITY_OK" "Preflight connector capacity checks passed (postgres=${usage_pct}%, connectTasks=${running_tasks})"
      return 0
    fi
    sleep 2
  done

  rg_error "$prefix" "PRE_CONNECTOR_CAPACITY_FAIL" "Preflight connector capacity checks failed"
  docker compose exec -T postgres psql -U postgres -d postgres -tAc \
    "select 'max=' || current_setting('max_connections') || ',active=' || count(*) from pg_stat_activity;" >&2 || true
  curl -fsS "${connect_url}/connectors" >&2 || true
  return 1
}
