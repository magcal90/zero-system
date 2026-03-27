package com.zero.tests.contract;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OrchestratorCatalogAlignmentTest {

    private final ContractTestSupport support = new ContractTestSupport();

    @Test
    void rollBetCatalogStatusesAndTopicsMatchCanonicalPolicy() throws IOException {
        Map<String, Map<String, Object>> byName = contractsByName();

        Map<String, Object> placed = byName.get("roll-bet-placed");
        assertNotNull(placed, "roll-bet-placed contract must exist");
        assertEquals("active", placed.get("status"));
        assertEquals("zero.wagering.evt.v1", placed.get("topic"));
        assertEquals("roll-bet.placed.v1", placed.get("eventType"));
        assertCompatibilityAlias(placed, "roll-bet-placed");

        Map<String, Object> continued = byName.get("roll-bet-continued");
        assertNotNull(continued, "roll-bet-continued contract must exist");
        assertEquals("active", continued.get("status"));
        assertEquals("zero.orchestrator.evt.v1", continued.get("topic"));
        assertEquals("roll-bet.continued.v1", continued.get("eventType"));
        assertCompatibilityAlias(continued, "roll-bet-continued");

        Map<String, Object> completed = byName.get("roll-bet-completed");
        assertNotNull(completed, "roll-bet-completed contract must exist");
        assertEquals("active", completed.get("status"));
        assertEquals("zero.orchestrator.evt.v1", completed.get("topic"));
        assertEquals("roll-bet.completed.v1", completed.get("eventType"));
        assertCompatibilityAlias(completed, "roll-bet-completed");
    }

    @Test
    void rollBetPlacedYamlContractContainsCoreWorkflowFields() throws IOException {
        var contractPath = support.eventContractsDir().resolve("roll-bet-placed.yaml");
        String contract = Files.readString(contractPath);
        assertTrue(contract.contains("rollBetId"), "roll-bet-placed contract must define rollBetId");
        assertTrue(contract.contains("betId"), "roll-bet-placed contract must define betId");
        assertTrue(contract.contains("initialStake"), "roll-bet-placed contract must define initialStake");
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
        assertNotNull(aliases, "compatibilityEventTypes must be declared for roll-bet migration");
        List<String> values = (List<String>) aliases;
        assertTrue(values.contains(expectedLegacyAlias),
                "compatibilityEventTypes must include legacy alias " + expectedLegacyAlias);
    }
}
