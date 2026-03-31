package com.zero.architecture;

import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.RestController;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;

class WebLayerArchitectureTest extends BaseArchitectureTest {

    @Test
    void restControllersResideInApplicationWebPackages() {
        classes()
                .that().areAnnotatedWith(RestController.class)
                .should().resideInAnyPackage("com.zero..application..")
                .check(CLASSES);
    }
}
