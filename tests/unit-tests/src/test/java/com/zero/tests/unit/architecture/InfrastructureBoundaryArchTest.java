package com.zero.tests.unit.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

class InfrastructureBoundaryArchTest {

    @Test
    void infrastructureDoesNotDependOnBusinessServicePackages() {
        JavaClasses imported = new ClassFileImporter().importPackages("com.zero.infrastructure");

        noClasses()
                .that().resideInAPackage("com.zero.infrastructure..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "com.zero.wagering..",
                        "com.zero.pool..",
                        "com.zero.dividend..",
                        "com.zero.settlement..",
                        "com.zero.wallet..",
                        "com.zero.event..",
                        "com.zero.eventinfo..",
                        "com.zero.orchestrator..",
                        "com.zero.notification..",
                        "com.zero.saleterminal..",
                        "com.zero.onlinesale.."
                )
                .check(imported);
    }
}
