---
name: ref-proto-001
description: Refactor KafkaEventConsumer and PayloadValidator to remove schemaRef-based validation and use protobuf-typed payload validation. Update all call sites safely.
---

## Scope

- common/common-application (KafkaEventConsumer, PayloadValidator)
- All service messaging modules calling consume(envelope, schemaRef)
- Affected unit tests

## Do Not

- Do not introduce common-* → infrastructure dependency.
- Do not move event-type routing into KafkaEventConsumer.
- Do not modify unrelated modules.
- Do not introduce messaging → dataaccess dependency.

## Procedure

1. Change `KafkaEventConsumer.consume(envelope, schemaRef)` to `consume(envelope)`.
2. Change `PayloadValidator.validate(schemaRef, payload)` to `validate(payload)` (typed or generic).
3. Remove `SCHEMA_REFERENCE` constants if unused.
4. Update all consumer call sites accordingly.
5. Ensure EVENT_TYPE filtering remains in concrete consumer classes.
6. Update constructors and Spring wiring for changed validator signature.
7. Update affected unit tests.

## Verification

Follow Default Verification Commands from `.agents/README.md`.

Additionally, ensure:
- All messaging modules compile.
- No unused constants remain.
- ArchUnit tests still pass.