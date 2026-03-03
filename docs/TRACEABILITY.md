# Traceability

## Required Trace Chain
Every implemented behavior must be traceable through:

`UseCase -> API/Event Contract -> Schema -> Rule -> ADR -> Test Vector`

## Required Links by Artifact
- Use case (`docs/design/domain/usecases/*`) must link to:
  - OpenAPI or event contracts
  - relevant schema files
  - rule documents
- Contracts (`docs/specs/openapi/*`, `docs/contracts/events/*`) must link to schemas.
- Rules (`docs/design/domain/rules/*`, `docs/rules/horse-race/*`) must reference source rulebook or extracted appendix.
- ADRs must link to impacted contracts/rules where applicable.
- Test vectors (`docs/test-vectors/*`) must identify the rule and schema version they validate.

## Minimum Acceptance Rule
A change is incomplete if any hop in the trace chain is missing for touched behavior.

## Verification
Run `tools/verify-docs.sh` to enforce structural checks (links, ADR sync, event catalog consistency, module/service parity).
