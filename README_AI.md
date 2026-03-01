# README_AI.md

## Purpose
This file is the operating guide for AI-assisted work in this repository.
It defines where source-of-truth documentation lives and how updates should be made.

## Documentation Source of Truth
- Core docs root: `docs/`
- Agent model and RACI: `AGENTS.md`
- ADRs: `docs/adr/`
- OpenAPI specs: `docs/specs/openapi/`
- Event contracts: `docs/contracts/events/`
- Event payload schemas: `docs/schemas/events/`

## Required Workflow for AI Changes
1. Read affected specs first (`docs/design`, `docs/adr`, `docs/schemas`).
2. Apply code or docs changes in small, reviewable slices.
3. Update related contracts when behavior changes:
   - REST/API changes -> `docs/specs/openapi/`
   - Kafka/event changes -> `docs/contracts/events/` and `docs/schemas/events/`
4. Add or update ADR when the architecture decision changes.
5. Verify links and naming conventions before finalizing.

## Quality Gates for Documentation
- Paths and links resolve from their file location.
- Topic names and versions follow ADR-010.
- API paths and response semantics match controllers.
- Event contracts reference an existing schema file.
- ADR index remains aligned with the ADR files in `docs/adr/`.

## Suggested Commands
```bash
rg --files docs
rg -n "@RequestMapping|@GetMapping|@PostMapping|@PatchMapping" -S --glob '*Controller.java' .
rg -n "^# ADR-|^\*\*Status:\*\*|^## Status" docs/adr/*.md
```
