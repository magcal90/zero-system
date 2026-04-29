#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

APPLY=0
STRICT=0

usage() {
  cat <<'EOF'
Usage: ./scripts/purge_legacy_selection_rows.sh [--apply] [--strict]

Purges legacy index-only settlement rows where canonical selection key/ref data is absent.

Default mode is dry-run and prints candidate row counts only.

Options:
  --apply   Execute DELETE statements.
  --strict  Exit non-zero when candidates exist (useful in CI dry-run).
  --help    Show this help.
EOF
}

while [[ $# -gt 0 ]]; do
  case "$1" in
    --apply)
      APPLY=1
      shift
      ;;
    --strict)
      STRICT=1
      shift
      ;;
    --help|-h)
      usage
      exit 0
      ;;
    *)
      printf 'Unknown argument: %s\n' "$1" >&2
      usage >&2
      exit 1
      ;;
  esac
done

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

compose ps --services --filter status=running | grep -Fxq postgres || {
  printf 'postgres container is not running\n' >&2
  exit 1
}

PSQL=(compose exec -T postgres psql -U postgres -v ON_ERROR_STOP=1 -P pager=off -d settlement_service)

count_query="
SELECT
  (SELECT COUNT(*)
   FROM settlement_bet
   WHERE selection_index >= 0
     AND COALESCE(selection_key, '') = ''
     AND selection_mask_1 = 0
     AND selection_mask_2 = 0
     AND selection_mask_3 = 0
     AND selection_mask_4 = 0) AS settlement_bet_candidates,
  (SELECT COUNT(*)
   FROM bet_settlement
   WHERE selection_index >= 0
     AND COALESCE(selection_key, '') = ''
     AND selection_mask_1 = 0
     AND selection_mask_2 = 0
     AND selection_mask_3 = 0
     AND selection_mask_4 = 0) AS bet_settlement_candidates;
"

read -r settlement_bet_candidates bet_settlement_candidates < <("${PSQL[@]}" -At -F $'\t' -c "$count_query")

total_candidates=$((settlement_bet_candidates + bet_settlement_candidates))

printf '[LEGACY-SELECTION-PURGE] mode=%s settlement_bet=%s bet_settlement=%s total=%s\n' \
  "$([[ "$APPLY" == "1" ]] && echo "apply" || echo "dry-run")" \
  "$settlement_bet_candidates" \
  "$bet_settlement_candidates" \
  "$total_candidates"

if [[ "$STRICT" == "1" && "$total_candidates" -gt 0 && "$APPLY" != "1" ]]; then
  printf '[LEGACY-SELECTION-PURGE][FAIL] candidates found in dry-run strict mode\n' >&2
  exit 2
fi

if [[ "$APPLY" != "1" ]]; then
  exit 0
fi

delete_sql="
BEGIN;
DELETE FROM bet_settlement
WHERE selection_index >= 0
  AND COALESCE(selection_key, '') = ''
  AND selection_mask_1 = 0
  AND selection_mask_2 = 0
  AND selection_mask_3 = 0
  AND selection_mask_4 = 0;

DELETE FROM settlement_bet
WHERE selection_index >= 0
  AND COALESCE(selection_key, '') = ''
  AND selection_mask_1 = 0
  AND selection_mask_2 = 0
  AND selection_mask_3 = 0
  AND selection_mask_4 = 0;
COMMIT;
"

"${PSQL[@]}" -c "$delete_sql" >/dev/null

read -r post_settlement_bet post_bet_settlement < <("${PSQL[@]}" -At -F $'\t' -c "$count_query")
post_total=$((post_settlement_bet + post_bet_settlement))

printf '[LEGACY-SELECTION-PURGE][APPLY] remaining settlement_bet=%s bet_settlement=%s total=%s\n' \
  "$post_settlement_bet" \
  "$post_bet_settlement" \
  "$post_total"

if [[ "$post_total" -ne 0 ]]; then
  printf '[LEGACY-SELECTION-PURGE][FAIL] purge incomplete\n' >&2
  exit 3
fi

printf '[LEGACY-SELECTION-PURGE][PASS] completed\n'
