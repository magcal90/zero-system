---
name: arch-guard-001
description: Add or update Maven Enforcer and ArchUnit boundary rules to enforce Clean Architecture constraints.
---

## Scope

- infrastructure module
- tests/unit-tests (ArchUnit tests)
- Maven Enforcer rules
- Any new service modules requiring boundary protection

## Do Not

- Do not weaken existing boundary rules.
- Do not introduce exceptions unless strictly justified.
- Do not bypass violations by relocating code improperly.
- Do not mix governance logic into executable skills.

## Procedure

1. Identify the architectural boundary that needs enforcement.
2. Update or add:
    - Maven Enforcer dependency bans (if module-level restriction).
    - ArchUnit tests (if package-level restriction).
3. Ensure rules cover:
    - domain.core must not depend on infrastructure.
    - messaging must not depend on dataaccess.
    - infrastructure must not depend on service domain packages.
4. Run tests and resolve violations properly (do not suppress blindly).
5. Ensure rules are precise and not overly broad.

## Verification

Follow Default Verification Commands from `.agents/README.md`.

Additionally:
- `mvn -pl tests/unit-tests -am test -DskipITs`
- Confirm violations fail the build when intentionally introduced (sanity check).