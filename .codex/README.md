# Codex Workspace

## Purpose
This directory holds Codex-specific bootstrap and workflow material for this repository.

## Files
- `bootstrap.md` - mandatory context for every Codex session
- `prompt.md` - long-form implementation prompt
- `config.toml` - native Codex project configuration (active)

## Usage
Start a session with:

```bash
scripts/start_codex.sh --model gpt-5-codex
```

For task-driven work, use `bootstrap.md` as the first context file and then select the relevant prompt from `docs/ai/` or `docs/PROMPTS.md`.
