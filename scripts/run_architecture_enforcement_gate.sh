#!/usr/bin/env bash
set -euo pipefail

ROOT_MODULES="pool-service,wagering-service,wallet-service,event-service,event-info-service,settlement-service,dividend-service,orchestrator-service,notification-service,sale-terminal-service,online-sale-service"
MAVEN_REPO_LOCAL="${MAVEN_REPO_LOCAL:-/tmp/zero-system-m2-arch}"
ARCH_GATE_WARN_TOTAL_SEC="${ARCH_GATE_WARN_TOTAL_SEC:-120}"
ARCH_GATE_WARN_ARCHUNIT_SEC="${ARCH_GATE_WARN_ARCHUNIT_SEC:-60}"
GATE_START_TS="$(date +%s)"

phase_start() {
  date +%s
}

phase_end() {
  local name="$1"
  local start_ts="$2"
  local end_ts
  end_ts="$(date +%s)"
  local elapsed=$((end_ts - start_ts))
  echo "[arch-gate][timing] ${name}: ${elapsed}s"
}

warn_if_exceeds() {
  local name="$1"
  local elapsed="$2"
  local threshold="$3"
  if (( elapsed > threshold )); then
    echo "[arch-gate][warn] ${name} exceeded warn threshold: ${elapsed}s > ${threshold}s"
  fi
}

echo "[arch-gate] Ignored Java source safety check..."
PHASE_TS="$(phase_start)"
./scripts/check_ignored_java_sources.sh
phase_end "ignored-java-source-check" "${PHASE_TS}"

echo "[arch-gate] Scope-aware test library dependency check..."
PHASE_TS="$(phase_start)"
python3 scripts/check_test_lib_scope.py --roots "${ROOT_MODULES}"
phase_end "test-lib-scope-check" "${PHASE_TS}"

echo "[arch-gate] Proto unpack stability pre-step..."
PHASE_TS="$(phase_start)"
rm -rf common-proto/target
# Build common-proto once in isolation so downstream reactor compile does not
# repeatedly trigger protobuf temp-dir cleanup races.
mvn -q -B -ntp -Dmaven.repo.local="${MAVEN_REPO_LOCAL}" -pl common-proto -am -DskipTests clean compile
phase_end "proto-unpack-prestep" "${PHASE_TS}"

echo "[arch-gate] Enforcer compile gate across covered service families..."
PHASE_TS="$(phase_start)"
mvn -q -B -ntp -Dmaven.repo.local="${MAVEN_REPO_LOCAL}" -pl "${ROOT_MODULES}" -am -DskipTests compile
phase_end "enforcer-compile-gate" "${PHASE_TS}"

echo "[arch-gate] ArchUnit architecture test gate..."
PHASE_TS="$(phase_start)"
mvn -q -B -ntp \
  -pl tests/unit-tests \
  -am \
  -Dmaven.repo.local="${MAVEN_REPO_LOCAL}" \
  -Dtest='com.zero.architecture.*' \
  -Dsurefire.failIfNoSpecifiedTests=false \
  test
phase_end "archunit-gate" "${PHASE_TS}"
ARCHUNIT_END_TS="$(date +%s)"
ARCHUNIT_ELAPSED="$((ARCHUNIT_END_TS - PHASE_TS))"
warn_if_exceeds "archunit-gate" "${ARCHUNIT_ELAPSED}" "${ARCH_GATE_WARN_ARCHUNIT_SEC}"

echo "[arch-gate] PASS"
GATE_END_TS="$(date +%s)"
GATE_TOTAL_ELAPSED="$((GATE_END_TS - GATE_START_TS))"
echo "[arch-gate][timing] total: ${GATE_TOTAL_ELAPSED}s"
warn_if_exceeds "total-gate" "${GATE_TOTAL_ELAPSED}" "${ARCH_GATE_WARN_TOTAL_SEC}"
