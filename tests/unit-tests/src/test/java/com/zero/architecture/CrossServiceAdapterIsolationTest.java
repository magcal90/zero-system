package com.zero.architecture;

import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

class CrossServiceAdapterIsolationTest extends BaseArchitectureTest {

    private static final String[][] ADAPTER_FAMILIES = {
            {ArchitecturePackages.POOL_DATAACCESS, ArchitecturePackages.POOL_MESSAGING},
            {ArchitecturePackages.WAGERING_DATAACCESS, ArchitecturePackages.WAGERING_MESSAGING},
            {ArchitecturePackages.WALLET_DATAACCESS, ArchitecturePackages.WALLET_MESSAGING},
            {ArchitecturePackages.EVENT_DATAACCESS, ArchitecturePackages.EVENT_MESSAGING},
            {ArchitecturePackages.EVENT_INFO_DATAACCESS, ArchitecturePackages.EVENT_INFO_MESSAGING},
            {ArchitecturePackages.SETTLEMENT_DATAACCESS, ArchitecturePackages.SETTLEMENT_MESSAGING},
            {ArchitecturePackages.DIVIDEND_DATAACCESS, ArchitecturePackages.DIVIDEND_MESSAGING},
            {ArchitecturePackages.ORCHESTRATOR_DATAACCESS, ArchitecturePackages.ORCHESTRATOR_MESSAGING},
            {ArchitecturePackages.NOTIFICATION_DATAACCESS, ArchitecturePackages.NOTIFICATION_MESSAGING}
    };

    @Test
    void adaptersDoNotDependOnOtherServiceAdapters() {
        for (int sourceIndex = 0; sourceIndex < ADAPTER_FAMILIES.length; sourceIndex++) {
            String[] sourceFamily = ADAPTER_FAMILIES[sourceIndex];
            for (int targetIndex = 0; targetIndex < ADAPTER_FAMILIES.length; targetIndex++) {
                if (sourceIndex == targetIndex) {
                    continue;
                }
                assertAdaptersDoNotDependOn(sourceFamily, ADAPTER_FAMILIES[targetIndex]);
            }
        }
    }

    @Test
    void poolAdaptersDoNotDependOnWageringAdapters() {
        assertAdaptersDoNotDependOn(ADAPTER_FAMILIES[0], ADAPTER_FAMILIES[1]);
    }

    private void assertAdaptersDoNotDependOn(String[] sourcePackages, String[] forbiddenPackages) {
        noClasses()
                .that().resideInAnyPackage(sourcePackages)
                .should().dependOnClassesThat().resideInAnyPackage(forbiddenPackages)
                .check(CLASSES);
    }
}
