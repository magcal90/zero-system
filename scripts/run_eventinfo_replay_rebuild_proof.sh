#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

TIMEOUT_SECONDS="${TIMEOUT_SECONDS:-180}"
REPORT_PATH="${REPORT_PATH:-/tmp/event-info-rebuild-proof.json}"
ALLOW_EMPTY=0

usage() {
  cat <<'EOF'
Usage: ./scripts/run_eventinfo_replay_rebuild_proof.sh [--timeout-seconds N] [--report PATH] [--allow-empty]

Rebuild proof flow:
1) Snapshot event-info projection state.
2) Truncate event-info projection tables.
3) Reset event-info consumer group offsets to earliest.
4) Restart event-info-service and wait for projection rebuild.
5) Compare pre/post parity snapshot.
EOF
}

while [[ $# -gt 0 ]]; do
  case "$1" in
    --timeout-seconds)
      TIMEOUT_SECONDS="$2"
      shift 2
      ;;
    --report)
      REPORT_PATH="$2"
      shift 2
      ;;
    --allow-empty)
      ALLOW_EMPTY=1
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

[[ "$TIMEOUT_SECONDS" =~ ^[1-9][0-9]*$ ]] || { echo "timeout must be positive integer" >&2; exit 1; }

if docker compose version >/dev/null 2>&1; then
  DOCKER_COMPOSE=(docker compose)
elif command -v docker-compose >/dev/null 2>&1; then
  DOCKER_COMPOSE=(docker-compose)
else
  echo "Missing docker compose" >&2
  exit 1
fi

compose() { "${DOCKER_COMPOSE[@]}" "$@"; }
compose_running() { compose ps --services --filter status=running | grep -Fxq "$1"; }

for svc in postgres kafka event-info-service; do
  compose_running "$svc" || { echo "[FAIL] service not running: $svc" >&2; exit 1; }
done

sql_snapshot() {
  compose exec -T postgres psql -U postgres -d event_info -A -t -F $'\t' -c "
WITH race_data AS (
  SELECT race_id::text AS race_id,
         meeting_id::text AS meeting_id,
         phase,
         COALESCE(official_outcome, '') AS official_outcome,
         total_stake_cents,
         total_payout_cents,
         total_wallet_credits_cents,
         to_char(updated_at AT TIME ZONE 'UTC', 'YYYY-MM-DD\"T\"HH24:MI:SS\"Z\"') AS updated_at
  FROM race_view
),
pool_data AS (
  SELECT pool_id::text AS pool_id,
         race_id::text AS race_id,
         pool_code,
         total_stake_cents,
         declared_dividend_cents,
         settled_payout_cents,
         COALESCE(to_char(settlement_updated_at AT TIME ZONE 'UTC', 'YYYY-MM-DD\"T\"HH24:MI:SS\"Z\"'), '') AS settlement_updated_at
  FROM pool_view
)
SELECT
  (SELECT COUNT(*) FROM race_data),
  (SELECT COUNT(*) FROM pool_data),
  (SELECT COALESCE(md5(string_agg(
      race_id || '|' || meeting_id || '|' || phase || '|' || official_outcome || '|' ||
      total_stake_cents::text || '|' || total_payout_cents::text || '|' || total_wallet_credits_cents::text || '|' || updated_at,
      '||' ORDER BY race_id
  )), 'EMPTY') FROM race_data),
  (SELECT COALESCE(md5(string_agg(
      pool_id || '|' || race_id || '|' || pool_code || '|' ||
      total_stake_cents::text || '|' || declared_dividend_cents::text || '|' || settled_payout_cents::text || '|' || settlement_updated_at,
      '||' ORDER BY pool_id
  )), 'EMPTY') FROM pool_data);
" | tail -n 1
}

read -r pre_race_count pre_pool_count pre_race_hash pre_pool_hash < <(sql_snapshot)

if [[ "$ALLOW_EMPTY" != "1" && "${pre_race_count:-0}" == "0" ]]; then
  echo "[FAIL] pre-snapshot has zero races; run a runtime scenario first (or use --allow-empty)" >&2
  exit 2
fi

compose stop event-info-service >/dev/null
compose exec -T postgres psql -U postgres -d event_info -v ON_ERROR_STOP=1 -c "TRUNCATE TABLE pool_view, race_view;" >/dev/null

TOPICS=(
  zero.event.evt.v1
  zero.pool.evt.v1
  zero.settlement.evt.v1
  zero.wagering.evt.v1
  zero.dividend.evt.v1
  zero.orchestrator.evt.v1
)

for topic in "${TOPICS[@]}"; do
  compose exec -T kafka /opt/kafka/bin/kafka-consumer-groups.sh \
    --bootstrap-server kafka:9092 \
    --group event-info-service \
    --topic "$topic" \
    --reset-offsets --to-earliest --execute >/dev/null 2>&1 || true
done

compose start event-info-service >/dev/null

start_ts="$(date +%s)"
while true; do
  read -r cur_race_count cur_pool_count _ _ < <(sql_snapshot)
  if [[ "${cur_race_count:-0}" -ge "${pre_race_count:-0}" && "${cur_pool_count:-0}" -ge "${pre_pool_count:-0}" ]]; then
    break
  fi
  now_ts="$(date +%s)"
  if (( now_ts - start_ts >= TIMEOUT_SECONDS )); then
    break
  fi
  sleep 2
done

read -r post_race_count post_pool_count post_race_hash post_pool_hash < <(sql_snapshot)

generated_at="$(date -u +"%Y-%m-%dT%H:%M:%SZ")"
python3 - "$REPORT_PATH" "$generated_at" \
  "$pre_race_count" "$pre_pool_count" "$pre_race_hash" "$pre_pool_hash" \
  "$post_race_count" "$post_pool_count" "$post_race_hash" "$post_pool_hash" <<'PY'
import json
import sys

(report_path, generated_at,
 pre_race_count, pre_pool_count, pre_race_hash, pre_pool_hash,
 post_race_count, post_pool_count, post_race_hash, post_pool_hash) = sys.argv[1:]

pre_race_count = int(pre_race_count or "0")
pre_pool_count = int(pre_pool_count or "0")
post_race_count = int(post_race_count or "0")
post_pool_count = int(post_pool_count or "0")

pass_counts = (pre_race_count == post_race_count) and (pre_pool_count == post_pool_count)
pass_hash = (pre_race_hash == post_race_hash) and (pre_pool_hash == post_pool_hash)
passed = pass_counts and pass_hash

doc = {
    "check": "event-info-replay-rebuild-proof",
    "generatedAt": generated_at,
    "before": {
        "raceCount": pre_race_count,
        "poolCount": pre_pool_count,
        "raceHash": pre_race_hash,
        "poolHash": pre_pool_hash,
    },
    "after": {
        "raceCount": post_race_count,
        "poolCount": post_pool_count,
        "raceHash": post_race_hash,
        "poolHash": post_pool_hash,
    },
    "pass": passed,
    "countParity": pass_counts,
    "hashParity": pass_hash,
}
with open(report_path, "w", encoding="utf-8") as fh:
    json.dump(doc, fh, indent=2)
print(json.dumps(doc, indent=2))
print(f"[EVENTINFO-REBUILD] report={report_path}")
PY

if python3 - "$REPORT_PATH" <<'PY'
import json
import sys
doc = json.load(open(sys.argv[1], "r", encoding="utf-8"))
raise SystemExit(0 if doc.get("pass") else 2)
PY
then
  echo "[PASS] Event-info replay rebuild parity confirmed"
  exit 0
fi

echo "[FAIL] Event-info replay rebuild parity mismatch" >&2
exit 2
