#!/usr/bin/env bash
set -euo pipefail

ROOT_MODULES="pool-service,wagering-service,wallet-service,event-service,event-info-service,settlement-service,dividend-service,orchestrator-service,notification-service,sale-terminal-service,online-sale-service"
MAVEN_REPO_LOCAL="${MAVEN_REPO_LOCAL:-/tmp/zero-system-m2-arch}"

echo "[arch-gate] Ignored Java source safety check..."
./scripts/check_ignored_java_sources.sh

echo "[arch-gate] Scope-aware test library dependency check..."
python3 scripts/check_test_lib_scope.py --roots "${ROOT_MODULES}"

echo "[arch-gate] Proto unpack stability pre-step..."
rm -rf common-proto/target/protoc-dependencies common-proto/target/dependency-maven-plugin-markers

echo "[arch-gate] Enforcer compile gate across covered service families..."
mvn -q -B -ntp -Dmaven.repo.local="${MAVEN_REPO_LOCAL}" -pl "${ROOT_MODULES}" -am -DskipTests compile

echo "[arch-gate] ArchUnit architecture test gate..."
mvn -q -B -ntp \
  -pl tests/unit-tests \
  -am \
  -Dmaven.repo.local="${MAVEN_REPO_LOCAL}" \
  -Dtest='com.zero.architecture.*' \
  -Dsurefire.failIfNoSpecifiedTests=false \
  test

echo "[arch-gate] PASS"
