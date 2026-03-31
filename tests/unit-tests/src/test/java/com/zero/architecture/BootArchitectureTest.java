package com.zero.architecture;

import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

class BootArchitectureTest extends BaseArchitectureTest {

    @Test
    void nonBootCodeDoesNotDependOnBootPackages() {
        noClasses()
                .that().resideOutsideOfPackages(ArchitecturePackages.BOOT_PACKAGES)
                .should().dependOnClassesThat().resideInAnyPackage(ArchitecturePackages.BOOT_PACKAGES)
                .check(CLASSES);
    }
}
