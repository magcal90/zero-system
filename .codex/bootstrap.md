# Zero System Codex Bootstrap

Use this repository as a specification-driven engineering workspace.

## Read First
1. `README_AI.md`
2. `AGENTS.md`
3. `CONTRIBUTING.md`
4. `docs/PROMPTS.md`

Then load the task-specific sources in this order:
1. `docs/adr/`
2. `docs/contracts/events/event-catalog.yaml`
3. `docs/specs/openapi/`
4. `docs/services/`
5. `common-proto/`
6. `docs/architecture/`

## Operating Rules
- Work only inside this repository.
- Keep changes bounded to the current slice.
- Do not guess through documentation conflicts.
- Preserve service boundaries, topic naming, and schema versioning.
- Update contracts and docs in the same slice when interfaces change.
- Run verification after meaningful changes.
- Follow module taxonomy: `*-api`, `*-usecase`, `*-domain-core`, `*-persistence-adapter`, `*-messaging-adapter`, `*-boot`.
- Use `docs/architecture/MODULE-RENAMING.md` when touching module references.

## Stop Conditions
- Contract conflict
- Missing specification
- Approval-required action
- Unrepairable test/build failure
- Ambiguous business rule

## Default Verification
```bash
tools/verify-docs.sh
scripts/run_contract_tests.sh
```
