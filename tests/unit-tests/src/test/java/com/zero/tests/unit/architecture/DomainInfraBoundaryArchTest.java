package com.zero.tests.unit.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

class DomainInfraBoundaryArchTest {

    @Test
    void domainCoreDoesNotDependOnInfrastructure() {
        JavaClasses imported = new ClassFileImporter().importPackages("com.zero..");

        noClasses()
                .that().resideInAnyPackage(
                        "com.zero.wagering.domain.core..",
                        "com.zero.pool.domain.core..",
                        "com.zero.dividend.domain.core..",
                        "com.zero.settlement.domain.core..",
                        "com.zero.wallet.domain.core..",

                        "com.zero.event.domain.core..",
                        "com.zero.event.domain.event..",
                        "com.zero.event.domain.model..",
                        "com.zero.event.domain.spi..",

                        "com.zero.eventinfo.domain.core..",
                        "com.zero.eventinfo.domain.model..",
                        "com.zero.eventinfo.domain.spi..",

                        "com.zero.orchestrator.domain.event..",
                        "com.zero.orchestrator.domain.model..",
                        "com.zero.orchestrator.domain.spi..",

                        "com.zero.notification.domain.event..",
                        "com.zero.notification.domain.model..",
                        "com.zero.notification.domain.spi.."
                )
                .should().dependOnClassesThat().resideInAnyPackage("com.zero.infrastructure..")
                .check(imported);
    }

    @Test
    void domainCoreDoesNotDependOnSpring() {
        JavaClasses imported = new ClassFileImporter().importPackages("com.zero..");

        noClasses()
                .that().resideInAnyPackage(
                        "com.zero..domain.core..",
                        "com.zero..domain.model..",
                        "com.zero..domain.event..",
                        "com.zero..domain.spi.."
                )
                .should().dependOnClassesThat().resideInAnyPackage("org.springframework..")
                .check(imported);
    }

    @Test
    void applicationLayerDoesNotDependOnInfrastructure() {
        JavaClasses imported = new ClassFileImporter().importPackages("com.zero..");

        noClasses()
                .that().resideInAnyPackage(
                        // “clean” application packages
                        "com.zero..application..",
                        // legacy-ish package-info style still present
                        "com.zero..domain.application.service.."
                )
                .should().dependOnClassesThat().resideInAnyPackage("com.zero.infrastructure..")
                .check(imported);
    }

    @Test
    void messagingDoesNotDependOnDataAccess() {
        JavaClasses imported = new ClassFileImporter().importPackages("com.zero..");

        noClasses()
                .that().resideInAnyPackage("com.zero..messaging..")
                .should().dependOnClassesThat().resideInAnyPackage("com.zero..dataaccess..")
                .check(imported);
    }

    @Test
    void infrastructureDoesNotDependOnDomainCore() {
        JavaClasses imported = new ClassFileImporter().importPackages("com.zero.infrastructure..");

        noClasses()
                .that().resideInAPackage("com.zero.infrastructure..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "com.zero..domain.core..",
                        "com.zero..domain.model..",
                        "com.zero..domain.event.."
                )
                .check(imported);
    }
}