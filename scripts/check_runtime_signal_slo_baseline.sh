#!/usr/bin/env bash
set -euo pipefail

# Baseline policy (strict mode maximums; tighter is allowed, looser is not).
BASE_EVENTINFO_WARN_MAX=180
BASE_EVENTINFO_STRICT_MAX=240
BASE_OUTBOX_WARN_COUNT_MAX=500
BASE_OUTBOX_FAIL_COUNT_MAX=2000
BASE_OUTBOX_WARN_AGE_MAX=30
BASE_OUTBOX_FAIL_AGE_MAX=120
BASE_LAG_WARN_MAX=100
BASE_LAG_FAIL_MAX=1000

# Effective values (mirrors readiness defaults when env not provided).
EVENTINFO_WARN="${EVENTINFO_FRESHNESS_THRESHOLD_WARN:-180}"
EVENTINFO_STRICT="${EVENTINFO_FRESHNESS_THRESHOLD_STRICT:-240}"
OUTBOX_WARN_COUNT="${OUTBOX_WARN_COUNT:-500}"
OUTBOX_FAIL_COUNT="${OUTBOX_FAIL_COUNT:-2000}"
OUTBOX_WARN_AGE="${OUTBOX_WARN_AGE_MINUTES:-30}"
OUTBOX_FAIL_AGE="${OUTBOX_FAIL_AGE_MINUTES:-120}"
LAG_WARN="${LAG_WARN_THRESHOLD:-100}"
LAG_FAIL="${LAG_FAIL_THRESHOLD:-1000}"

is_int() {
  [[ "$1" =~ ^[0-9]+$ ]]
}

fail() {
  echo "[SLO-BASELINE][FAIL] $*" >&2
  exit 1
}

for value in \
  "$EVENTINFO_WARN" "$EVENTINFO_STRICT" \
  "$OUTBOX_WARN_COUNT" "$OUTBOX_FAIL_COUNT" \
  "$OUTBOX_WARN_AGE" "$OUTBOX_FAIL_AGE" \
  "$LAG_WARN" "$LAG_FAIL"; do
  is_int "$value" || fail "non-integer threshold detected: $value"
done

(( EVENTINFO_WARN <= EVENTINFO_STRICT )) || fail "event-info warn threshold must be <= strict threshold"
(( OUTBOX_WARN_COUNT <= OUTBOX_FAIL_COUNT )) || fail "outbox warn count must be <= fail count"
(( OUTBOX_WARN_AGE <= OUTBOX_FAIL_AGE )) || fail "outbox warn age must be <= fail age"
(( LAG_WARN <= LAG_FAIL )) || fail "consumer lag warn threshold must be <= fail threshold"

(( EVENTINFO_WARN <= BASE_EVENTINFO_WARN_MAX )) || fail "event-info warn threshold loosened: ${EVENTINFO_WARN} > ${BASE_EVENTINFO_WARN_MAX}"
(( EVENTINFO_STRICT <= BASE_EVENTINFO_STRICT_MAX )) || fail "event-info strict threshold loosened: ${EVENTINFO_STRICT} > ${BASE_EVENTINFO_STRICT_MAX}"
(( OUTBOX_WARN_COUNT <= BASE_OUTBOX_WARN_COUNT_MAX )) || fail "outbox warn count loosened: ${OUTBOX_WARN_COUNT} > ${BASE_OUTBOX_WARN_COUNT_MAX}"
(( OUTBOX_FAIL_COUNT <= BASE_OUTBOX_FAIL_COUNT_MAX )) || fail "outbox fail count loosened: ${OUTBOX_FAIL_COUNT} > ${BASE_OUTBOX_FAIL_COUNT_MAX}"
(( OUTBOX_WARN_AGE <= BASE_OUTBOX_WARN_AGE_MAX )) || fail "outbox warn age loosened: ${OUTBOX_WARN_AGE} > ${BASE_OUTBOX_WARN_AGE_MAX}"
(( OUTBOX_FAIL_AGE <= BASE_OUTBOX_FAIL_AGE_MAX )) || fail "outbox fail age loosened: ${OUTBOX_FAIL_AGE} > ${BASE_OUTBOX_FAIL_AGE_MAX}"
(( LAG_WARN <= BASE_LAG_WARN_MAX )) || fail "lag warn threshold loosened: ${LAG_WARN} > ${BASE_LAG_WARN_MAX}"
(( LAG_FAIL <= BASE_LAG_FAIL_MAX )) || fail "lag fail threshold loosened: ${LAG_FAIL} > ${BASE_LAG_FAIL_MAX}"

cat <<EOF
[SLO-BASELINE][PASS] strict baseline thresholds within lock
  eventInfoWarn=${EVENTINFO_WARN}
  eventInfoStrict=${EVENTINFO_STRICT}
  outboxWarnCount=${OUTBOX_WARN_COUNT}
  outboxFailCount=${OUTBOX_FAIL_COUNT}
  outboxWarnAgeMinutes=${OUTBOX_WARN_AGE}
  outboxFailAgeMinutes=${OUTBOX_FAIL_AGE}
  lagWarn=${LAG_WARN}
  lagFail=${LAG_FAIL}
EOF
