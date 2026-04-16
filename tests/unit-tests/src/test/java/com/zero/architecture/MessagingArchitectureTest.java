package com.zero.architecture;

import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

class MessagingArchitectureTest extends BaseArchitectureTest {

    @Test
    void messagingAdapterDoesNotDependOnPersistenceAdapter() {
        noClasses()
                .that().resideInAnyPackage(ArchitecturePackages.MESSAGING_ADAPTER_PACKAGES)
                .should().dependOnClassesThat().resideInAnyPackage(ArchitecturePackages.PERSISTENCE_ADAPTER_PACKAGES)
                .check(CLASSES);
    }
}
