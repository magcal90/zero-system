# PROMPTS.md

## Overview
Example prompts for Codex in Zero Project.

---

## SAA Prompts
- "As System Architect Agent, review ADR-001 for event strategy."  
- "As System Architect Agent, update CONTEXT-MAP.md for Event Info Service."  

## DEA Prompts
- "As Domain Expert Agent, validate betSelection.yaml for BOX and SYSTEM bets."   
- "As Domain Expert Agent, update BET-RULES.md with Place Forecast definition."  

## DSA Prompts
- "As Data & Schema Agent, generate JSON schema for wallet.yaml."  
- "As Data & Schema Agent, create Liquibase script for Race start times."  

## SDA Prompts
- "As Service Developer Agent, scaffold wallet-service with wallet.yaml schema."  
- "As Service Developer Agent, implement OnlineWageringService API saga."  

## EWA Prompts
- "As Event & Workflow Agent, define Kafka topics for RollBet events."  
- "As Event & Workflow Agent, create PlantUML for roll bet orchestration."  

## QTA Prompts
- "As QA & Test Agent, generate contract tests for wallet-service."  
- "As QA & Test Agent, simulate WIN and PLACE settlement."  

## DOA Prompts
- "As DevOps Agent, generate GitHub Actions pipeline for schema validation."  
- "As DevOps Agent, create K8s manifests for wagering-service."  


```
act as the Zero Project agents and references docs/AGENTS.md, docs/PROMPTS.md  plus DEA, DSA & SDA 
 review the common/common-domain advise the java class, data structure, table for domain object such as bet, ticket.

▌ test and verify the bet and betSelection can capture all the bet types win, pla, fct, pft, tce, tro, qdo,qtt, roll-win, ttr for simple, box, banker, double banker and system bet selection types,
  the bitmap is crucial and is the single source of truth for the bet selections. It coulde be used to recontruct the bet selection string, 
  verify the selection and populate the Approximated dividend and investment bitmap(for fast resulting).
  
  
 - Drop a short “session bootstrap” message (pasted or kept in a snippet manager) that tells Codex to 
 act as the Zero Project agents and references docs/AGENTS.md plus any role you need (e.g., “For this conversation, act as the SDA. Follow
  docs/AGENTS.md and PROMPTS.md.”).
  - When you kick off a task, paste the relevant excerpt too (roles list, RACI, flows) so it’s inside the current context; Codex immediately treats it as instructions.
  - Keep PROMPTS.md handy: take one of its seed prompts, tweak it for the specific task, and send it right after the bootstrap message.
  - If you often need the full instructions automatically, add a small helper script (or shell alias) that cat’s docs/AGENTS.md and docs/PROMPTS.md into your first Codex message.
```