package com.zero.architecture;

import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

class ApplicationServiceArchitectureTest extends BaseArchitectureTest {

    @Test
    void applicationServiceDoesNotDependOnAdaptersOrBoot() {
        noClasses()
                .that().resideInAnyPackage(ArchitecturePackages.APPLICATION_SERVICE_PACKAGES)
                .should().dependOnClassesThat().resideInAnyPackage(
                        "com.zero..dataaccess..",
                        "com.zero..messaging..",
                        "com.zero..boot.."
                )
                .check(CLASSES);
    }

    @Test
    void applicationDeliveryDoesNotDependOnDataaccessOrMessaging() {
        noClasses()
                .that().resideInAnyPackage(ArchitecturePackages.APPLICATION_PACKAGES)
                .should().dependOnClassesThat().resideInAnyPackage(
                        "com.zero..dataaccess..",
                        "com.zero..messaging.."
                )
                .check(CLASSES);
    }
}
