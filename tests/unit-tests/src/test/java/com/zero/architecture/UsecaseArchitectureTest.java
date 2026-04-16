package com.zero.architecture;

import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

class UsecaseArchitectureTest extends BaseArchitectureTest {

    @Test
    void usecaseDoesNotDependOnAdaptersOrBoot() {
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
        noClasses()
                .that().resideInAnyPackage(ArchitecturePackages.API_PACKAGES)
                .should().dependOnClassesThat().resideInAnyPackage(
                        "com.zero..dataaccess..",
                        "com.zero..messaging.."
                )
                .check(CLASSES);
    }
}
