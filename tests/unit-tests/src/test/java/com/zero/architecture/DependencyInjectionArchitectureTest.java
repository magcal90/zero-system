package com.zero.architecture;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noFields;

class DependencyInjectionArchitectureTest extends BaseArchitectureTest {

    @Test
    void domainAndApplicationServiceDoNotUseFieldInjection() {
        noFields()
                .that().areDeclaredInClassesThat().resideInAnyPackage(ArchitecturePackages.NO_FIELD_INJECTION_PACKAGES)
                .should().beAnnotatedWith(Autowired.class)
                .check(CLASSES);
    }
}
