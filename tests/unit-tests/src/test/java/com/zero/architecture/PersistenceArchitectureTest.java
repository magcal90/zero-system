package com.zero.architecture;

import jakarta.persistence.Entity;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;

class PersistenceArchitectureTest extends BaseArchitectureTest {

    @Test
    void jpaEntitiesStayInPersistenceAdapterLayer() {
        // JPA annotations are infrastructure concerns and must stay inside persistence adapters.
        classes()
                .that().areAnnotatedWith(Entity.class)
                .should().resideInAnyPackage(ArchitecturePackages.PERSISTENCE_ADAPTER_PACKAGES)
                .check(CLASSES);
    }
}
