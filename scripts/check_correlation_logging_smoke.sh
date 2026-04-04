#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

fail() {
  echo "[CORR-SMOKE][FAIL] $*" >&2
  exit 1
}

pass() {
  echo "[CORR-SMOKE][PASS] $*"
}

require_file() {
  local path="$1"
  [[ -f "$path" ]] || fail "missing file: $path"
}

require_pattern() {
  local path="$1"
  local pattern="$2"
  if command -v rg >/dev/null 2>&1; then
    rg -n "$pattern" "$path" >/dev/null || fail "pattern '$pattern' not found in $path"
  else
    grep -nE "$pattern" "$path" >/dev/null || fail "pattern '$pattern' not found in $path"
  fi
}

require_file "platform/zero-web-starter/src/main/java/com/zero/platform/web/correlation/CorrelationIdFilter.java"
require_pattern "platform/zero-web-starter/src/main/java/com/zero/platform/web/correlation/CorrelationIdFilter.java" "X-Correlation-Id|correlationId"

require_file "platform/zero-kafka-starter/src/main/java/com/zero/platform/kafka/logging/KafkaMdcRecordInterceptor.java"
require_pattern "platform/zero-kafka-starter/src/main/java/com/zero/platform/kafka/logging/KafkaMdcRecordInterceptor.java" "correlationId|requestId|MDC"

require_file "platform/zero-observability-starter/src/main/resources/logback-spring.xml"
require_pattern "platform/zero-observability-starter/src/main/resources/logback-spring.xml" "%mdc\\{correlationId|%mdc\\{requestId|correlationId"

require_pattern "scripts/run_int001_happy_path.sh" "req-int001-1|correlationId|requestId"
require_pattern "scripts/run_rollbet_runtime_proof.sh" "correlationId|requestId|workflowId"
require_pattern "scripts/run_rollbet_recovery_proof.sh" "correlationId|requestId|workflowId"

pass "correlation/logging coverage checks passed"
