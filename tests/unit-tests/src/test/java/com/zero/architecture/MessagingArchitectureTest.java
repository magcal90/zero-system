package com.zero.architecture;

import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

class MessagingArchitectureTest extends BaseArchitectureTest {

    @Test
    void messagingDoesNotDependOnDataaccess() {
        noClasses()
                .that().resideInAnyPackage(ArchitecturePackages.MESSAGING_PACKAGES)
                .should().dependOnClassesThat().resideInAnyPackage(ArchitecturePackages.DATAACCESS_PACKAGES)
                .check(CLASSES);
    }
}
