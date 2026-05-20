package com.zero.architecture;

import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

class ModularizationGuardrailTest extends BaseArchitectureTest {

    @Test
    void poolDoesNotDependOnSettlementOrDividendInternals() {
        noClasses()
                .that().resideInAnyPackage("com.zero.pool..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "com.zero.settlement..",
                        "com.zero.dividend.."
                )
                .check(CLASSES);
    }

    @Test
    void settlementDoesNotDependOnPoolPersistenceOrDomainInternals() {
        noClasses()
                .that().resideInAnyPackage("com.zero.settlement..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "com.zero.pool.dataaccess..",
                        "com.zero.pool.domain.core..",
                        "com.zero.pool.domain.model..",
                        "com.zero.pool.domain.event..",
                        "com.zero.pool.messaging..",
                        "com.zero.pool.boot.."
                )
                .check(CLASSES);
    }

    @Test
    void settlementDoesNotDependOnStandaloneDividendServiceInternals() {
        noClasses()
                .that().resideInAnyPackage("com.zero.settlement..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "com.zero.dividend.application..",
                        "com.zero.dividend.dataaccess..",
                        "com.zero.dividend.messaging..",
                        "com.zero.dividend.boot.."
                )
                .check(CLASSES);
    }

    @Test
    void eventInfoDoesNotDependOnWriteSideServiceInternals() {
        noClasses()
                .that().resideInAnyPackage("com.zero.eventinfo..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "com.zero.wagering.domain.core..",
                        "com.zero.wagering.dataaccess..",
                        "com.zero.pool.domain.core..",
                        "com.zero.pool.dataaccess..",
                        "com.zero.settlement.domain.core..",
                        "com.zero.settlement.dataaccess..",
                        "com.zero.wallet.domain.core..",
                        "com.zero.wallet.dataaccess.."
                )
                .check(CLASSES);
    }

    @Test
    void notificationDoesNotDependOnCoreBettingServiceInternals() {
        noClasses()
                .that().resideInAnyPackage("com.zero.notification..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "com.zero.wagering.domain.core..",
                        "com.zero.wagering.dataaccess..",
                        "com.zero.pool.domain.core..",
                        "com.zero.pool.dataaccess..",
                        "com.zero.settlement.domain.core..",
                        "com.zero.settlement.dataaccess..",
                        "com.zero.wallet.domain.core..",
                        "com.zero.wallet.dataaccess.."
                )
                .check(CLASSES);
    }

    @Test
    void orchestratorDoesNotDependOnServicePersistenceInternals() {
        noClasses()
                .that().resideInAnyPackage("com.zero.orchestrator..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "com.zero.wagering.dataaccess..",
                        "com.zero.pool.dataaccess..",
                        "com.zero.settlement.dataaccess..",
                        "com.zero.wallet.dataaccess..",
                        "com.zero.event.dataaccess..",
                        "com.zero.eventinfo.dataaccess.."
                )
                .check(CLASSES);
    }
}
