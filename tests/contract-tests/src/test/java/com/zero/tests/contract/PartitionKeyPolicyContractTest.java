package com.zero.tests.contract;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertTrue;

class PartitionKeyPolicyContractTest {

    private final ContractTestSupport support = new ContractTestSupport();

    @Test
    void activeCatalogProducersAreCoveredByPartitionKeyPolicy() throws IOException {
        Map<String, Object> policy = support.loadYaml(
                support.repoRoot().resolve("docs/contracts/events/partition-key-policy.yaml"));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> rules = (List<Map<String, Object>>) policy.get("policy");

        Set<String> allowedProducers = new LinkedHashSet<>();
        for (Map<String, Object> rule : rules) {
            allowedProducers.add(String.valueOf(rule.get("producer")));
        }

        List<Map<String, Object>> contracts = support.loadCatalogContracts();
        Set<String> missing = new LinkedHashSet<>();
        for (Map<String, Object> contract : contracts) {
            if (!"active".equals(String.valueOf(contract.get("status")))) {
                continue;
            }
            String producer = String.valueOf(contract.get("producer"));
            if (!allowedProducers.contains(producer)) {
                missing.add(String.valueOf(contract.get("eventName")) + " -> " + producer);
            }
        }

        assertTrue(missing.isEmpty(), "active contract producers missing in partition-key policy: " + missing);
    }
}

