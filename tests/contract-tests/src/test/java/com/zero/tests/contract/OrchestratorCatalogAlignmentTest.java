package com.zero.tests.contract;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class OrchestratorCatalogAlignmentTest {

    private final ContractTestSupport support = new ContractTestSupport();

    @Test
    void rollBetCatalogStatusesAndTopicsMatchCanonicalPolicy() throws Exception {
        Map<String, Map<String, Object>> byName = contractsByName();

        Map<String, Object> placed = byName.get("roll-bet-placed");
        assertThat(placed).as("roll-bet-placed contract must exist").isNotNull();
        assertThat(placed.get("status")).isEqualTo("active");
        assertThat(placed.get("topic")).isEqualTo("zero.wagering.evt.v1");
        assertThat(placed.get("eventType")).isEqualTo("roll-bet.placed.v1");
        assertCompatibilityAlias(placed, "roll-bet-placed");

        Map<String, Object> continued = byName.get("roll-bet-continued");
        assertThat(continued).as("roll-bet-continued contract must exist").isNotNull();
        assertThat(continued.get("status")).isEqualTo("active");
        assertThat(continued.get("topic")).isEqualTo("zero.orchestrator.evt.v1");
        assertThat(continued.get("eventType")).isEqualTo("roll-bet.continued.v1");
        assertCompatibilityAlias(continued, "roll-bet-continued");

        Map<String, Object> completed = byName.get("roll-bet-completed");
        assertThat(completed).as("roll-bet-completed contract must exist").isNotNull();
        assertThat(completed.get("status")).isEqualTo("active");
        assertThat(completed.get("topic")).isEqualTo("zero.orchestrator.evt.v1");
        assertThat(completed.get("eventType")).isEqualTo("roll-bet.completed.v1");
        assertCompatibilityAlias(completed, "roll-bet-completed");
    }

    @Test
    void rollBetPlacedYamlContractContainsCoreWorkflowFields() throws Exception {
        var contractPath = support.eventContractsDir().resolve("roll-bet-placed.yaml");
        String contract = Files.readString(contractPath);
        assertThat(contract.contains("rollBetId")).as("roll-bet-placed contract must define rollBetId").isTrue();
        assertThat(contract.contains("betId")).as("roll-bet-placed contract must define betId").isTrue();
        assertThat(contract.contains("initialStake")).as("roll-bet-placed contract must define initialStake").isTrue();
    }

    private Map<String, Map<String, Object>> contractsByName() throws IOException {
        List<Map<String, Object>> contracts = support.loadCatalogContracts();
        return contracts.stream().collect(java.util.stream.Collectors.toMap(
                c -> (String) c.get("eventName"),
                c -> c
        ));
    }

    @SuppressWarnings("unchecked")
    private void assertCompatibilityAlias(Map<String, Object> contract, String expectedLegacyAlias) {
        Object aliases = contract.get("compatibilityEventTypes");
        assertThat(aliases).as("compatibilityEventTypes must be declared for roll-bet migration").isNotNull();
        List<String> values = (List<String>) aliases;
        assertThat(values.contains(expectedLegacyAlias)).as("compatibilityEventTypes must include legacy alias " + expectedLegacyAlias).isTrue();
    }
}
