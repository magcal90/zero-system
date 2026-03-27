# 011 JSON Kafka Contract Standardization

Status: Completed

## Goal
Make JSON the canonical Kafka contract model for Zero while retaining protobuf only for approved gRPC APIs.

## Scope
- Align `docs/contracts/events/` and architecture docs to the JSON-first rule.
- Identify legacy protobuf-first Kafka assumptions in code, tests, and generators.
- Record the staged cleanup backlog without mixing it into unrelated runtime changes.

## Out of Scope
- Full removal of `common-proto` in this slice.
- Rewriting all tests and event fixtures in the same change.
- Runtime verification changes unrelated to contract-source standardization.

## Planned Work
1. Accept an ADR making JSON canonical for Kafka event contracts.
2. Update event governance and service docs to treat `docs/contracts/events/` as authoritative.
3. Mark `common-proto` event references as compatibility-only for Kafka.
4. Migrate validation/tooling away from protobuf-first assumptions.
5. Remove obsolete Kafka event proto definitions after the last dependency is gone.

## Exit Criteria
- Architecture and contract docs consistently say Kafka contracts are JSON-first.
- Remaining protobuf usage is explicitly limited to approved gRPC surfaces or tracked migration debt.
- Follow-on code/test cleanup is captured as bounded backlog.

## Delivered
1. ADR-021 is accepted and records JSON as the canonical Kafka contract model.
2. `docs/contracts/events/` governance docs define canonical Kafka contract ownership and treat `common-proto` as compatibility-only for Kafka.
3. Follow-on implementation slices were split into bounded execution tasks (`012`-`016`, `114`) instead of mixing scope into one large change.

## Verification
- `python3 scripts/check_event_contract_compatibility.py`
- `./scripts/check_event_catalog_idempotency.sh`
- `rg -n "protobuf|JSON" docs/contracts/events docs/adr common-proto`
