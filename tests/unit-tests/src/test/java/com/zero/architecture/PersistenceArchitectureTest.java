package com.zero.architecture;

import jakarta.persistence.Entity;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;

class PersistenceArchitectureTest extends BaseArchitectureTest {

    @Test
    void jpaEntitiesStayInDataaccessLayer() {
        classes()
                .that().areAnnotatedWith(Entity.class)
                .should().resideInAnyPackage(ArchitecturePackages.DATAACCESS_PACKAGES)
                .check(CLASSES);
    }
}
