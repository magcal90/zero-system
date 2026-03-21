# Task 020: MVP 2.0 WS-2 Query Surface Expansion

## Status
Completed.

## Goal
Provide customer/admin read surfaces needed to inspect account activity and trace a transaction end-to-end during demo and operations.

## Scope
- Customer read APIs for account ticket history and bet transaction history.
- Admin/investigation APIs by `requestId`, `ticketId`, `betId`, `correlationId`.
- Basic pagination and filtering on list endpoints where result volume can grow.
- Documentation updates for endpoint usage and trace workflow.

## Source Of Truth
1. `tasks/018-mvp-2.0-10-day-plan.md` (WS-2)
2. `docs/specs/openapi/`
3. `docs/generated/place-bet-sequence.puml`
4. `docs/generated/settlement-sequence.puml`
5. `docs/deployment/HORSE-RACING-MVP-DEMO.md`

## Deliverables
- Implemented customer/admin query endpoints in owning services.
- OpenAPI updates for newly exposed endpoints.
- Integration tests proving account history retrieval and trace lookup paths.
- Demo runbook section with query examples.

## Verification
- `mvn -pl wagering-service,settlement-service,wallet-service test`
- `./tools/verify-docs.sh`
- Manual endpoint checks via existing Postman/demo request set

Executed verification (focused):
- `mvn -pl wagering-service/wagering-application,settlement-service/settlement-application,wallet-service/wallet-application -am -Dtest=WageringTicketQueryControllerTest,SettlementQueryServiceTest,SettlementQueryControllerTest,WalletRestControllerTest -Dsurefire.failIfNoSpecifiedTests=false test`

## Stop Conditions
- Read surfaces expose inconsistent identifiers across services.
- No trace path from API response to underlying event/request correlation.
- API changes merged without spec/docs updates.
