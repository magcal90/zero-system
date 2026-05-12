# README_AI

## Purpose
This file is the canonical onboarding guide for AI-assisted engineering in this repository.
Use it together with [AGENTS.md](AGENTS.md) and the docs under `docs/`.

## Source Of Truth
Read these sources in this order before making changes:

1. `docs/adr/`
2. `docs/contracts/events/event-catalog.yaml`
3. `docs/specs/openapi/`
4. `docs/services/`
5. `common-proto/`
6. `docs/architecture/`

If two sources conflict, stop and report the conflict instead of guessing.

## Required Workflow
1. Read the affected specs, ADRs, and contracts first.
2. Keep changes bounded to one reviewable slice.
3. Update related docs in the same change when behavior or interfaces move.
4. Run verification before finishing the slice.
5. Stop for missing specifications, contract conflicts, approval-required actions, or unrepairable test failures.

## Core Guardrails
- Preserve Clean Architecture and service boundaries.
- Preserve outbox + Debezium event flow rules.
- Do not invent new topics, event types, or API paths without updating canonical contracts.
- Treat `docs/contracts/events/` and `docs/specs/openapi/` as normative.
- Prefer targeted tests and diagnostics for the modules you changed.

## Module Naming Guardrail
- Use the current module taxonomy: `*-api`, `*-usecase`, `*-domain-core`, `*-persistence-adapter`, `*-messaging-adapter`, `*-boot`.
- Do not introduce new legacy names (`*-application`, `*-application-service`, `*-dataaccess`, `*-messaging`) in new modules.
- Reference: `docs/architecture/MODULE-RENAMING.md`.

## Bootstrap Entry Points
- Launcher: `scripts/start_codex.sh`
- Codex bootstrap: `.codex/bootstrap.md`
- Prompt catalog: `docs/PROMPTS.md`
- AI engineering guide: `docs/ai/ZERO_AI_ENGINEERING_GUIDE.md`
- Project synthesis layer: `docs/llm-wiki/index.md`

## LLM Wiki Rule
- Use `docs/llm-wiki/` for orientation and cross-document synthesis.
- Do not treat the wiki as normative when it conflicts with canonical contracts,
  ADRs, rules, or schemas.
- Update the relevant wiki page and `docs/llm-wiki/log.md` when a change alters
  architecture understanding, business truth, flow semantics, test meaning, or
  active project risks.

## Verification Commands
```bash
tools/verify-docs.sh
scripts/run_contract_tests.sh
```
