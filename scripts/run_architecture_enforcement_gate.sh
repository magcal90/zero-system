#!/usr/bin/env bash
set -euo pipefail

ROOT_MODULES="pool-service,wagering-service,wallet-service,event-service,event-info-service,settlement-service,dividend-service,orchestrator-service,notification-service,sale-terminal-service,online-sale-service"

echo "[arch-gate] Ignored Java source safety check..."
./scripts/check_ignored_java_sources.sh

echo "[arch-gate] Scope-aware test library dependency check..."
python3 scripts/check_test_lib_scope.py --roots "${ROOT_MODULES}"

echo "[arch-gate] Enforcer compile gate across covered service families..."
mvn -q -pl "${ROOT_MODULES}" -am -DskipTests compile

echo "[arch-gate] ArchUnit architecture test gate..."
mvn -q \
  -pl tests/unit-tests \
  -am \
  -Dmaven.repo.local=/tmp/zero-system-m2-arch \
  -Dtest='com.zero.architecture.*' \
  -Dsurefire.failIfNoSpecifiedTests=false \
  test

echo "[arch-gate] PASS"
