# Task 052: API Error Contract Normalization

## Status
Completed.

## Goal
Normalize API error response structure and error codes across active REST services.

## Scope
1. Define canonical error schema fields and code taxonomy.
2. Align service responses with the canonical contract.
3. Update OpenAPI specs to match runtime behavior.

## Acceptance
1. Error responses are consistent across services for equivalent classes of failure.
2. OpenAPI and runtime error payloads match.
3. Existing happy-path behavior remains unchanged.

## Regression Gate
- targeted service tests for invalid input and business rejection paths
- `./scripts/run_int001_happy_path.sh`

## Delivered
1. Normalized wagering REST error payload to `code`, `message`, `timestamp`.
2. Normalized wallet REST error payload to `code`, `message`, `timestamp`.
3. Updated wagering and wallet OpenAPI specs with explicit `ErrorResponse` schema and mapped error responses.

## Verification
- `make openapi-lint`
- `mvn -pl tests/contract-tests -am -Dtest=OpenApiImplementationParityTest,ServiceContractDocumentationCoverageTest test`
- `mvn -pl wagering-service/wagering-application -am -Dtest=WageringRestIntegrationTest -Dsurefire.failIfNoSpecifiedTests=false test`
- `mvn -pl wallet-service/wallet-application -am -Dtest=WalletExceptionHandlerTest -Dsurefire.failIfNoSpecifiedTests=false test`
