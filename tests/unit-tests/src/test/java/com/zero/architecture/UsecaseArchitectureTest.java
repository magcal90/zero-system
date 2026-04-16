package com.zero.architecture;

import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

class UsecaseArchitectureTest extends BaseArchitectureTest {

    @Test
    void usecaseDoesNotDependOnAdaptersOrBoot() {
        // Usecase layer stays inward-facing and must not compile against outer adapters/boot.
        noClasses()
                .that().resideInAnyPackage(ArchitecturePackages.USECASE_PACKAGES)
                .should().dependOnClassesThat().resideInAnyPackage(
                        "com.zero..dataaccess..",
                        "com.zero..messaging..",
                        "com.zero..boot.."
                )
                .check(CLASSES);
    }

    @Test
    void apiDoesNotDependOnPersistenceOrMessagingAdapters() {
        // API layer remains delivery-only and cannot directly couple to persistence/messaging adapters.
        noClasses()
                .that().resideInAnyPackage(ArchitecturePackages.API_PACKAGES)
                .should().dependOnClassesThat().resideInAnyPackage(
                        "com.zero..dataaccess..",
                        "com.zero..messaging.."
                )
                .check(CLASSES);
    }
}
