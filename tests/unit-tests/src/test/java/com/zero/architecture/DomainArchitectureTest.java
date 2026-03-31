package com.zero.architecture;

import org.junit.jupiter.api.Test;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

class DomainArchitectureTest extends BaseArchitectureTest {

    @Test
    void domainCoreIsFrameworkAndAdapterFree() {
        noClasses()
                .that().resideInAnyPackage(ArchitecturePackages.DOMAIN_CORE_PACKAGES)
                .should().dependOnClassesThat().resideInAnyPackage(
                        "org.springframework..",
                        "org.apache.kafka..",
                        "org.springframework.kafka..",
                        "jakarta.persistence..",
                        "com.zero..application..",
                        "com.zero..dataaccess..",
                        "com.zero..messaging..",
                        "com.zero..boot.."
                )
                .check(CLASSES);
    }

    @Test
    void domainCoreShouldNotUseFrameworkAnnotations() {
        noClasses()
                .that().resideInAnyPackage(ArchitecturePackages.DOMAIN_CORE_PACKAGES)
                .should().beAnnotatedWith(Component.class)
                .orShould().beAnnotatedWith(Service.class)
                .orShould().beAnnotatedWith(Entity.class)
                .orShould().beAnnotatedWith(Table.class)
                .check(CLASSES);
    }
}
