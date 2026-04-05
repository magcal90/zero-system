#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

fail() {
  echo "[LOG-CONTRACT][FAIL] $*" >&2
  exit 1
}

pass() {
  echo "[LOG-CONTRACT][PASS] $*"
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

LOGBACK_FILE="platform/zero-observability-starter/src/main/resources/logback-spring.xml"
FILTER_FILE="platform/zero-web-starter/src/main/java/com/zero/platform/web/correlation/CorrelationIdFilter.java"
KAFKA_INTERCEPTOR_FILE="platform/zero-kafka-starter/src/main/java/com/zero/platform/kafka/logging/KafkaMdcRecordInterceptor.java"

require_file "$LOGBACK_FILE"
require_file "$FILTER_FILE"
require_file "$KAFKA_INTERCEPTOR_FILE"

# JSON structured logging must retain core fields used by dashboards and triage.
require_pattern "$LOGBACK_FILE" "LoggingEventCompositeJsonEncoder"
require_pattern "$LOGBACK_FILE" "\"service\":\"\\$\\{appName\\}\""
require_pattern "$LOGBACK_FILE" "\"env\":\"\\$\\{obsEnv\\}\""
require_pattern "$LOGBACK_FILE" "\"correlationId\":\"%mdc\\{correlationId:-\\}\""
require_pattern "$LOGBACK_FILE" "\"requestId\":\"%mdc\\{requestId:-\\}\""
require_pattern "$LOGBACK_FILE" "\"eventType\":\"%mdc\\{eventType:-\\}\""
require_pattern "$LOGBACK_FILE" "\"topic\":\"%mdc\\{kafkaTopic:-\\}\""
require_pattern "$LOGBACK_FILE" "\"workflowId\":\"%mdc\\{workflowId:-\\}\""

# Request correlation and Kafka MDC enrichment hooks must stay present.
require_pattern "$FILTER_FILE" "X-Correlation-Id|correlationId|requestId"
require_pattern "$KAFKA_INTERCEPTOR_FILE" "MDC|correlationId|requestId|workflowId|eventType|kafkaTopic"

pass "structured logging contract checks passed"
