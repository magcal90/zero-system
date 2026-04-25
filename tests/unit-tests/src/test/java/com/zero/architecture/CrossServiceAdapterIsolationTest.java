package com.zero.architecture;

import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

class CrossServiceAdapterIsolationTest extends BaseArchitectureTest {

    private static final String[][] ADAPTER_FAMILIES = {
            {ArchitecturePackages.POOL_PERSISTENCE_ADAPTER, ArchitecturePackages.POOL_MESSAGING_ADAPTER},
            {ArchitecturePackages.WAGERING_PERSISTENCE_ADAPTER, ArchitecturePackages.WAGERING_MESSAGING_ADAPTER},
            {ArchitecturePackages.WALLET_PERSISTENCE_ADAPTER, ArchitecturePackages.WALLET_MESSAGING_ADAPTER},
            {ArchitecturePackages.EVENT_PERSISTENCE_ADAPTER, ArchitecturePackages.EVENT_MESSAGING_ADAPTER},
            {ArchitecturePackages.EVENT_INFO_PERSISTENCE_ADAPTER, ArchitecturePackages.EVENT_INFO_MESSAGING_ADAPTER},
            {ArchitecturePackages.SETTLEMENT_PERSISTENCE_ADAPTER, ArchitecturePackages.SETTLEMENT_MESSAGING_ADAPTER},
            {ArchitecturePackages.DIVIDEND_PERSISTENCE_ADAPTER, ArchitecturePackages.DIVIDEND_MESSAGING_ADAPTER},
            {ArchitecturePackages.ORCHESTRATOR_PERSISTENCE_ADAPTER, ArchitecturePackages.ORCHESTRATOR_MESSAGING_ADAPTER},
            {ArchitecturePackages.NOTIFICATION_PERSISTENCE_ADAPTER, ArchitecturePackages.NOTIFICATION_MESSAGING_ADAPTER},
            {ArchitecturePackages.ONLINE_SALE_PERSISTENCE_ADAPTER, ArchitecturePackages.ONLINE_SALE_MESSAGING_ADAPTER}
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
