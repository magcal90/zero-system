#!/usr/bin/env bash
set -eEuo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

GATE_RUN_ID="${GATE_RUN_ID:-$(date -u +%Y%m%dT%H%M%SZ)}"
GATE_STARTED_EPOCH="$(date +%s)"
OBSERVABILITY_OUT_DIR="${OBSERVABILITY_OUT_DIR:-/tmp/mvp-observability-${GATE_RUN_ID}}"

LOCK_FILE="/tmp/zero-mvp2-readiness.lock"
LOCK_STALE_SECONDS="${LOCK_STALE_SECONDS:-21600}"
if command -v flock >/dev/null 2>&1; then
  exec 9>"$LOCK_FILE"
  if ! flock -n 9; then
    echo "Another readiness gate run is active. Wait for it to finish, then rerun." >&2
    exit 1
  fi
  printf '%s\n' "$$" 1>&9
  trap 'rm -f "$LOCK_FILE"' EXIT
else
  now_epoch="$(date +%s)"
  if [[ -f "$LOCK_FILE" ]]; then
    existing_pid="$(cat "$LOCK_FILE" 2>/dev/null || true)"
    file_mtime="$(stat -c %Y "$LOCK_FILE" 2>/dev/null || echo 0)"
    file_age=$((now_epoch - file_mtime))
    if [[ -n "$existing_pid" ]] && kill -0 "$existing_pid" >/dev/null 2>&1; then
      echo "Another readiness gate run is active (pid=${existing_pid}). Wait for it to finish, then rerun." >&2
      exit 1
    fi
    if (( file_age >= LOCK_STALE_SECONDS )); then
      echo "Removing stale readiness lock: ${LOCK_FILE} (age=${file_age}s, pid=${existing_pid:-unknown})" >&2
      rm -f "$LOCK_FILE"
    else
      echo "Readiness lock exists without active pid but is not stale yet (age=${file_age}s, threshold=${LOCK_STALE_SECONDS}s)." >&2
      echo "Wait or remove ${LOCK_FILE} manually if you are sure no run is active." >&2
      exit 1
    fi
  fi
  printf '%s\n' "$$" >"$LOCK_FILE"
  trap 'rm -f "$LOCK_FILE"' EXIT
fi

POLICY_MODE="warn"
EVENTINFO_FRESHNESS_THRESHOLD_WARN="${EVENTINFO_FRESHNESS_THRESHOLD_WARN:-180}"
EVENTINFO_FRESHNESS_THRESHOLD_STRICT="${EVENTINFO_FRESHNESS_THRESHOLD_STRICT:-240}"
READINESS_SUMMARY_PATH="${READINESS_SUMMARY_PATH:-/tmp/mvp2-readiness-summary.json}"
PHASE_TIMINGS_FILE="${PHASE_TIMINGS_FILE:-/tmp/mvp2-readiness-phases-${GATE_RUN_ID}.tsv}"
PHASE_ARTIFACTS_FILE="${PHASE_ARTIFACTS_FILE:-/tmp/mvp2-readiness-artifacts-${GATE_RUN_ID}.tsv}"
STRICT_SKIP_ALLOWLIST_RAW="${MVP2_STRICT_SKIP_ALLOWLIST:-}"
SUMMARY_WRITTEN=0
CURRENT_PHASE=""
SKIP_COMPOSE_BUILD="${SKIP_COMPOSE_BUILD:-false}"
MVP2_READINESS_LGTM_OVERLAY="${MVP2_READINESS_LGTM_OVERLAY:-false}"

if [[ "${MVP2_READINESS_LGTM_OVERLAY,,}" == "true" ]]; then
  if [[ -z "${COMPOSE_FILE:-}" ]]; then
    export COMPOSE_FILE="docker-compose.yml:docker-compose.lgtm.yml"
  fi
  echo "[MVP2-READINESS] LGTM compose overlay enabled: COMPOSE_FILE=${COMPOSE_FILE}"
fi

usage() {
  cat <<'EOF'
Usage: ./scripts/run_mvp2_readiness_gate.sh [--warn-only|--strict]

Policy mode applies to:
  - check_outbox_backlog.sh
  - check_consumer_lag_slo.sh
Phase-scoped enforcement:
  - INT-001 phase uses scope=int001
  - Roll-bet phase uses scope=rollbet
  - Scope=all is intentionally not used in post-reset phases

Build behavior:
  - Set SKIP_COMPOSE_BUILD=true to run against prebuilt compose images.
  - In SKIP_COMPOSE_BUILD mode, this gate fails fast if required
    zero-system-* service images are missing.

Observability behavior:
  - docker-compose.yml includes the local LGTM/Grafana service by default.
  - Set MVP2_READINESS_LGTM_OVERLAY=true only to also apply
    docker-compose.lgtm.yml during readiness.
EOF
}

check_docker_daemon() {
  local timeout_sec="${MVP2_DOCKER_READY_TIMEOUT_SEC:-20}"
  local start_ts
  local now_ts
  local elapsed
  start_ts="$(date +%s)"
  while true; do
    if docker info >/dev/null 2>&1; then
      return 0
    fi
    now_ts="$(date +%s)"
    elapsed=$((now_ts - start_ts))
    if (( elapsed >= timeout_sec )); then
      echo "Docker daemon is not reachable (timeout=${timeout_sec}s)." >&2
      echo "Ensure Docker is running and current user has Docker socket access, then rerun." >&2
      return 1
    fi
    sleep 1
  done
}

while [[ $# -gt 0 ]]; do
  case "$1" in
    --warn-only)
      POLICY_MODE="warn"
      shift
      ;;
    --strict)
      POLICY_MODE="strict"
      shift
      ;;
    --help|-h)
      usage
      exit 0
      ;;
    *)
      echo "Unknown argument: $1" >&2
      usage >&2
      exit 1
      ;;
  esac
done

check_docker_daemon

export SKIP_COMPOSE_BUILD

check_prebuilt_compose_images() {
  if [[ "${SKIP_COMPOSE_BUILD,,}" != "true" ]]; then
    return 0
  fi

  local missing=0
  local images=(
    zero-system-event-service:latest
    zero-system-wallet-service:latest
    zero-system-wagering-service:latest
    zero-system-pool-service:latest
    zero-system-dividend-service:latest
    zero-system-settlement-service:latest
    zero-system-notification-service:latest
    zero-system-event-info-service:latest
    zero-system-online-sale-service:latest
    zero-system-orchestrator-service:latest
  )

  for img in "${images[@]}"; do
    if ! docker image inspect "${img}" >/dev/null 2>&1; then
      echo "[MVP2-READINESS][FAIL] missing prebuilt image in SKIP_COMPOSE_BUILD mode: ${img}" >&2
      missing=1
    fi
  done

  if (( missing != 0 )); then
    echo "[MVP2-READINESS][FAIL] prebuilt compose image check failed." >&2
    echo "Build/tag images first, for example:" >&2
    echo "  ./scripts/build-boot-image.sh --runtime jlink <module> zero-system-<service>:latest" >&2
    exit 1
  fi
}

check_prebuilt_compose_images

step() {
  printf '\n=== %s ===\n' "$1"
}

record_phase_result() {
  local name="$1"
  local status="$2"
  local duration="$3"
  printf '%s\t%s\t%s\n' "$name" "$status" "$duration" >>"$PHASE_TIMINGS_FILE"
}

record_phase_artifact() {
  local phase="$1"
  local path="$2"
  printf '%s\t%s\n' "$phase" "$path" >>"$PHASE_ARTIFACTS_FILE"
}

write_readiness_summary() {
  local status="$1"
  local failed_phase="${2:-}"
  if [[ "$SUMMARY_WRITTEN" == "1" ]]; then
    return 0
  fi
  SUMMARY_WRITTEN=1
  python3 - "$PHASE_TIMINGS_FILE" "$PHASE_ARTIFACTS_FILE" "$READINESS_SUMMARY_PATH" "$GATE_RUN_ID" "$POLICY_MODE" "$status" "$failed_phase" "$GATE_STARTED_EPOCH" "$STRICT_SKIP_ALLOWLIST_RAW" <<'PY'
import csv
import json
import os
import sys
import time
from datetime import datetime, timezone

phase_path, artifact_path, out_path, run_id, mode, status, failed_phase, started_epoch, strict_skip_allowlist_raw = sys.argv[1:11]
phases = []
artifacts_by_phase = {}
skipped_by_phase = {}
strict_skip_allowlist = {
    item.strip() for item in strict_skip_allowlist_raw.split(",") if item.strip()
}

if os.path.exists(artifact_path):
    with open(artifact_path, encoding="utf-8") as f:
        reader = csv.reader(f, delimiter="\t")
        for row in reader:
            if len(row) != 2:
                continue
            phase_name, artifact = row
            artifacts_by_phase.setdefault(phase_name, [])
            exists = os.path.exists(artifact)
            entry = {
                "path": artifact,
                "exists": exists,
            }
            if exists and artifact.endswith(".json"):
                try:
                    payload = json.loads(open(artifact, encoding="utf-8").read())
                except Exception:
                    payload = None
                if isinstance(payload, dict):
                    artifact_status = payload.get("status")
                    if isinstance(artifact_status, str):
                        entry["status"] = artifact_status
                        if artifact_status.upper() == "SKIPPED":
                            skipped_by_phase.setdefault(phase_name, []).append(
                                {
                                    "path": artifact,
                                    "reason": payload.get("reason"),
                                }
                            )
                    artifact_pass = payload.get("pass")
                    if isinstance(artifact_pass, bool):
                        entry["pass"] = artifact_pass
            artifacts_by_phase[phase_name].append(entry)

if os.path.exists(phase_path):
    with open(phase_path, encoding="utf-8") as f:
        reader = csv.reader(f, delimiter="\t")
        for row in reader:
            if len(row) != 3:
                continue
            phase_name = row[0]
            phases.append(
                {
                    "name": phase_name,
                    "status": row[1],
                    "durationSeconds": int(row[2]),
                    "artifacts": artifacts_by_phase.get(phase_name, []),
                }
            )

started = int(started_epoch)
now = int(time.time())
summary_status = status
summary_failed_phase = failed_phase or None
strict_skip_violations = []
if mode == "strict":
    for phase_name, artifacts in skipped_by_phase.items():
        if phase_name not in strict_skip_allowlist:
            strict_skip_violations.append(
                {
                    "phase": phase_name,
                    "artifacts": artifacts,
                }
            )
if strict_skip_violations and summary_status == "PASS":
    summary_status = "FAIL"
    summary_failed_phase = strict_skip_violations[0]["phase"]

summary = {
    "generatedAt": datetime.now(timezone.utc).isoformat().replace("+00:00", "Z"),
    "runId": run_id,
    "mode": mode,
    "status": summary_status,
    "failedPhase": summary_failed_phase,
    "totalDurationSeconds": max(0, now - started),
    "phaseCount": len(phases),
    "phases": phases,
    "strictSkipAllowlist": sorted(strict_skip_allowlist),
    "strictSkipViolations": strict_skip_violations,
}
with open(out_path, "w", encoding="utf-8") as f:
    json.dump(summary, f, indent=2)
print(f"[MVP2-READINESS] summary={out_path}")
PY
}

fail_if_summary_not_pass() {
  python3 - "$READINESS_SUMMARY_PATH" <<'PY'
import json
import sys
from pathlib import Path

summary_path = Path(sys.argv[1])
if not summary_path.exists():
    raise SystemExit(0)
data = json.loads(summary_path.read_text(encoding="utf-8"))
if data.get("status") == "PASS":
    raise SystemExit(0)
failed = data.get("failedPhase") or "unknown"
print(f"[MVP2-READINESS][FAIL] summary status={data.get('status')} failedPhase={failed}", file=sys.stderr)
if data.get("strictSkipViolations"):
    print("[MVP2-READINESS][FAIL] strict skip violations detected", file=sys.stderr)
raise SystemExit(1)
PY
}

on_readiness_error() {
  local exit_code="$?"
  local failed_phase="${CURRENT_PHASE:-unknown}"
  if [[ "$failed_phase" == "unknown" && -f "$PHASE_TIMINGS_FILE" ]]; then
    failed_phase="$(
      awk -F '\t' '$2 == "FAIL" { failed = $1 } END { if (failed != "") print failed }' "$PHASE_TIMINGS_FILE"
    )"
    failed_phase="${failed_phase:-unknown}"
  fi
  write_readiness_summary "FAIL" "$failed_phase"
  ./scripts/check_mvp2_readiness_summary_schema.sh "$READINESS_SUMMARY_PATH" || true
  ./scripts/check_mvp2_readiness_artifact_consistency.sh "$READINESS_SUMMARY_PATH" || true
  ./scripts/print_mvp2_readiness_summary.sh "$READINESS_SUMMARY_PATH" || true
  exit "$exit_code"
}

run_phase() {
  local name="$1"
  shift
  step "$name"
  CURRENT_PHASE="$name"
  local start_ts
  local end_ts
  local duration
  local rc
  start_ts="$(date +%s)"
  if "$@"; then
    rc=0
  else
    rc=$?
  fi
  end_ts="$(date +%s)"
  duration=$((end_ts - start_ts))
  if [[ "$rc" -eq 0 ]]; then
    record_phase_result "$name" "PASS" "$duration"
    CURRENT_PHASE=""
  else
    record_phase_result "$name" "FAIL" "$duration"
  fi
  if [[ -n "${PHASE_ARTIFACTS:-}" ]]; then
    local artifact
    IFS=';' read -r -a artifacts <<<"${PHASE_ARTIFACTS}"
    for artifact in "${artifacts[@]}"; do
      [[ -n "$artifact" ]] || continue
      record_phase_artifact "$name" "$artifact"
    done
  fi
  return "$rc"
}

phase_identity_compat_window() {
  if [[ "$POLICY_MODE" == "strict" ]]; then
    ./scripts/check_id_compat_window.sh --strict
  else
    ./scripts/check_id_compat_window.sh
  fi
}

phase_correlation_logging_smoke() {
  ./scripts/check_correlation_logging_smoke.sh
}

phase_structured_logging_contract() {
  ./scripts/check_structured_logging_contract.sh
}

phase_metrics_label_cardinality() {
  ./scripts/check_metrics_label_cardinality.sh
}

phase_runtime_signal_slo_baseline() {
  ./scripts/check_runtime_signal_slo_baseline.sh
}

phase_orchestrator_identity_policy_lock_check() {
  ./scripts/check_orchestrator_identity_policy.sh
  if [[ "$POLICY_MODE" == "strict" ]]; then
    ./scripts/check_identity_policy_drift.sh --strict
  else
    ./scripts/check_identity_policy_drift.sh --warn-only
  fi
}

phase_outbox_backlog_int001() {
  if [[ "$POLICY_MODE" == "strict" ]]; then
    ./scripts/check_outbox_backlog.sh --strict --scope int001
  else
    ./scripts/check_outbox_backlog.sh --warn-only --scope int001
  fi
}

phase_consumer_lag_int001() {
  if [[ "$POLICY_MODE" == "strict" ]]; then
    ./scripts/check_consumer_lag_slo.sh --strict --scope int001
  else
    ./scripts/check_consumer_lag_slo.sh --warn-only --scope int001
  fi
}

phase_eventinfo_projection_freshness() {
  if [[ "$POLICY_MODE" == "strict" ]]; then
    local attempts="${EVENTINFO_FRESHNESS_STRICT_ATTEMPTS:-4}"
    local sleep_sec="${EVENTINFO_FRESHNESS_STRICT_RETRY_SLEEP_SEC:-20}"
    local attempt=1
    local rc=0
    while (( attempt <= attempts )); do
      if ./scripts/check_eventinfo_projection_freshness.sh --threshold-seconds "${EVENTINFO_FRESHNESS_THRESHOLD_STRICT}"; then
        return 0
      else
        rc=$?
      fi
      if (( attempt == attempts )); then
        return "$rc"
      fi
      echo "[EVENTINFO-FRESHNESS] strict attempt ${attempt}/${attempts} failed (rc=${rc}); retrying in ${sleep_sec}s..."
      sleep "$sleep_sec"
      ((attempt++))
    done
    return "$rc"
  fi
  ./scripts/check_eventinfo_projection_freshness.sh --warn-only --threshold-seconds "${EVENTINFO_FRESHNESS_THRESHOLD_WARN}"
}

phase_outbox_backlog_rollbet() {
  if [[ "$POLICY_MODE" == "strict" ]]; then
    ./scripts/check_outbox_backlog.sh --strict --scope rollbet
  else
    ./scripts/check_outbox_backlog.sh --warn-only --scope rollbet
  fi
}

phase_consumer_lag_rollbet() {
  if [[ "$POLICY_MODE" == "strict" ]]; then
    ./scripts/check_consumer_lag_slo.sh --strict --scope rollbet
  else
    ./scripts/check_consumer_lag_slo.sh --warn-only --scope rollbet
  fi
}

phase_openapi_consumer_smoke_pack() {
  if [[ "$POLICY_MODE" == "strict" ]]; then
    ./scripts/run_openapi_consumer_smoke_pack.sh --strict
  else
    ./scripts/run_openapi_consumer_smoke_pack.sh --warn-only
  fi
}

phase_no_synthetic_settlement_fixtures() {
  ./scripts/check_no_synthetic_settlement_fixtures.sh
}

phase_bettype_semantics_smoke() {
  ./scripts/check_bettype_semantics_smoke.sh --report /tmp/bettype-semantics-smoke.json
}

phase_online_sale_trace_smoke() {
  local require_downstream="${ONLINE_SALE_TRACE_REQUIRE_DOWNSTREAM:-false}"
  if [[ "$POLICY_MODE" == "strict" && "${ONLINE_SALE_TRACE_REQUIRE_DOWNSTREAM_IN_STRICT:-false}" == "true" ]]; then
    require_downstream="true"
  fi
  ONLINE_SALE_TRACE_REQUIRE_DOWNSTREAM="${require_downstream}" ./scripts/run_online_sale_trace_smoke.sh
}

phase_lgtm_runtime_ready() {
  ./scripts/ensure_lgtm_runtime_ready.sh
}

phase_otlp_correlation_proof() {
  if [[ "$POLICY_MODE" == "strict" ]]; then
    ./scripts/check_otlp_correlation_proof.sh --strict
  else
    ./scripts/check_otlp_correlation_proof.sh --warn-only
  fi
}

phase_demo_observability_stack() {
  ./scripts/run_demo_observability_stack.sh \
    --int001 \
    --out-dir "${OBSERVABILITY_OUT_DIR}"
}

phase_orchestrator_runtime_ready() {
  ./scripts/ensure_orchestrator_runtime_ready.sh
}

phase_race_portal_runtime_smoke() {
  if [[ "$POLICY_MODE" == "strict" ]]; then
    RACE_PORTAL_RUNTIME_REQUIRE_ORCHESTRATOR="${RACE_PORTAL_RUNTIME_REQUIRE_ORCHESTRATOR:-true}" ./scripts/check_race_portal_runtime_smoke.sh
  else
    ./scripts/check_race_portal_runtime_smoke.sh
  fi
}

trap on_readiness_error ERR

PHASE_ARTIFACTS="/tmp/int001-wallet.json;/tmp/int001-settlement.json;/tmp/int001-latency.json;/tmp/runtime-slo-summary.json" run_phase "Core Runtime Verification" ./scripts/verify_runtime_mvp.sh

PHASE_ARTIFACTS="/tmp/orchestrator-runtime-readiness.json;/tmp/orchestrator-runtime-readiness.log" run_phase "Orchestrator Runtime Readiness" phase_orchestrator_runtime_ready

PHASE_ARTIFACTS="/tmp/race-portal-runtime-smoke.json" run_phase "Race Portal Runtime Smoke" phase_race_portal_runtime_smoke

PHASE_ARTIFACTS="/tmp/id-compat-window-report.json" run_phase "Identity Compatibility Window Check" phase_identity_compat_window

run_phase "Correlation Logging Smoke" phase_correlation_logging_smoke

run_phase "Structured Logging Contract Check" phase_structured_logging_contract

run_phase "Metrics Label Cardinality Check" phase_metrics_label_cardinality

run_phase "Runtime Signal SLO Baseline Lock" phase_runtime_signal_slo_baseline

run_phase "Orchestrator Identity Policy Lock Check" phase_orchestrator_identity_policy_lock_check

run_phase "Outbox Backlog Health (INT001 Scope)" phase_outbox_backlog_int001

run_phase "Consumer Lag SLO (INT001 Scope)" phase_consumer_lag_int001

PHASE_ARTIFACTS="/tmp/event-info-freshness.json" run_phase "Event-Info Projection Freshness" phase_eventinfo_projection_freshness

PHASE_ARTIFACTS="/tmp/event-info-rebuild-proof.json" run_phase "Event-Info Replay Rebuild Proof" ./scripts/run_eventinfo_rebuild_proof.sh --report /tmp/event-info-rebuild-proof.json

PHASE_ARTIFACTS="/tmp/settlement-wallet-reconciliation.json" run_phase "Settlement-Wallet Reconciliation (Strict)" ./scripts/reconcile_settlement_wallet.sh --older-than-minutes 240 --limit 200 --strict

PHASE_ARTIFACTS="/tmp/rollbet-workflow.json;/tmp/rollbet-orchestrator-events.log;/tmp/rollbet-wagering-events.log;/tmp/rollbet-pool-commands.log" run_phase "Roll-Bet Runtime Proof" ./scripts/run_rollbet_runtime_proof.sh

PHASE_ARTIFACTS="/tmp/rollbet-recovery-summary.json;/tmp/rollbet-recovery-workflow.json;/tmp/rollbet-recovery-orchestrator-events.log;/tmp/rollbet-recovery-orchestrator.log" run_phase "Roll-Bet Recovery Proof" ./scripts/run_rollbet_recovery_proof.sh

run_phase "Outbox Backlog Health (RollBet Scope)" phase_outbox_backlog_rollbet

run_phase "Consumer Lag SLO (RollBet Scope)" phase_consumer_lag_rollbet

PHASE_ARTIFACTS="/tmp/dup-proof.log" run_phase "Duplicate Replay Proof" ./scripts/run_duplicate_replay_proof.sh

run_phase "Out-of-Order Proof" ./scripts/run_out_of_order_leg_proof.sh

run_phase "Roll-Bet Chaos Matrix V3" ./scripts/run_rollbet_chaos_matrix_v3.sh

run_phase "DLQ Replay Certification" ./scripts/run_dlq_replay_certification.sh

run_phase "Stale Saga Reconciliation" ./scripts/reconcile_pool_requested_sagas.sh --int001

PHASE_ARTIFACTS="/tmp/openapi-smoke-summary.json;/tmp/openapi-smoke-runtime.log;/tmp/openapi-smoke-contract-tests.log;/tmp/openapi-smoke-openapi-lint.log" run_phase "OpenAPI Consumer Smoke Pack" phase_openapi_consumer_smoke_pack

run_phase "No Synthetic Settlement Fixtures Guard" phase_no_synthetic_settlement_fixtures

PHASE_ARTIFACTS="/tmp/bettype-semantics-smoke.json" run_phase "Bet-Type Semantics Smoke" phase_bettype_semantics_smoke

PHASE_ARTIFACTS="/tmp/lgtm-runtime-readiness.json;/tmp/lgtm-runtime-readiness.log" run_phase "LGTM Runtime Readiness" phase_lgtm_runtime_ready

PHASE_ARTIFACTS="/tmp/online-sale-trace-smoke.json" run_phase "Online-Sale Trace Smoke" phase_online_sale_trace_smoke

PHASE_ARTIFACTS="/tmp/otlp-correlation-proof.json" run_phase "OTLP Correlation Proof" phase_otlp_correlation_proof

PHASE_ARTIFACTS="${OBSERVABILITY_OUT_DIR}" run_phase "Demo Observability Stack (Bounded)" phase_demo_observability_stack

PHASE_ARTIFACTS="/tmp/mvp2-evidence-latest.json" run_phase "Evidence Bundle" env EVIDENCE_SINCE_EPOCH="${GATE_STARTED_EPOCH}" OBSERVABILITY_OUTPUT_DIR="${OBSERVABILITY_OUT_DIR}" ./scripts/build_mvp2_evidence_bundle.sh

write_readiness_summary "PASS"
./scripts/check_mvp2_readiness_summary_schema.sh "$READINESS_SUMMARY_PATH"
./scripts/check_mvp2_readiness_artifact_consistency.sh "$READINESS_SUMMARY_PATH"
./scripts/check_mvp2_strict_skip_guard.sh "$READINESS_SUMMARY_PATH"
fail_if_summary_not_pass
./scripts/print_mvp2_readiness_summary.sh "$READINESS_SUMMARY_PATH" || true

printf '\nMVP 2.0 readiness gate completed.\n'
