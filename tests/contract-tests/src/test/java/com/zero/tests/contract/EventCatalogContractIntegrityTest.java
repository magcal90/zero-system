package com.zero.tests.contract;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EventCatalogContractIntegrityTest {

    private static final Pattern TOPIC_PATTERN =
            Pattern.compile("^zero\\.[a-z0-9]+\\.(cmd|evt|pub)\\.v[1-9][0-9]*$");

    private static final String ACTIVE_STATUS = "active";

    private final ContractTestSupport support = new ContractTestSupport();

    @Test
    void eventCatalogHasUniqueEventNames() throws IOException {
        List<Map<String, Object>> contracts = support.loadCatalogContracts();
        assertNotNull(contracts, "event catalog contracts must be defined");
        assertFalse(contracts.isEmpty(), "event catalog contracts must not be empty");

        Set<String> seen = new HashSet<>();
        Set<String> duplicates = new HashSet<>();
        for (Map<String, Object> contract : contracts) {
            String eventName = asString(contract, "eventName");
            if (!seen.add(eventName)) {
                duplicates.add(eventName);
            }
        }
        assertTrue(duplicates.isEmpty(), "duplicate eventName entries found: " + duplicates);
    }

    @Test
    void contractTopicsFollowCanonicalVersioningPattern() throws IOException {
        List<Map<String, Object>> contracts = support.loadCatalogContracts();
        for (Map<String, Object> contract : contracts) {
            String eventName = asString(contract, "eventName");
            String topic = asString(contract, "topic");
            assertTrue(TOPIC_PATTERN.matcher(topic).matches(),
                    () -> "topic for event " + eventName + " must match zero.<service>.<type>.vN but was: " + topic);
        }
    }

    @Test
    void activeContractsReferenceExistingYamlContractDefinitions() throws IOException {
        List<Map<String, Object>> contracts = support.loadCatalogContracts();
        Path catalogDir = support.eventCatalogPath().getParent();

        for (Map<String, Object> contract : contracts) {
            if (!ACTIVE_STATUS.equals(contract.get("status"))) {
                continue;
            }

            String eventName = asString(contract, "eventName");
            String contractFile = asString(contract, "contractFile");

            Path contractPath = catalogDir.resolve(contractFile).normalize();
            assertTrue(contractPath.startsWith(support.repoRoot()),
                    () -> "contractFile for event " + eventName + " must resolve inside repository: " + contractFile);
            assertTrue(Files.exists(contractPath),
                    () -> "active event " + eventName + " references missing contract file: " + contractPath);

            Map<String, Object> spec = support.loadYaml(contractPath);
            @SuppressWarnings("unchecked")
            Map<String, Object> canonical = (Map<String, Object>) spec.get("canonical");
            assertNotNull(canonical, () -> "contract file for " + eventName + " must define canonical block");
            assertTrue(eventName.equals(String.valueOf(canonical.get("eventName"))),
                    () -> "canonical.eventName mismatch for " + eventName + " in " + contractPath);
        }
    }

    private String asString(Map<String, Object> contract, String key) {
        Object value = contract.get(key);
        assertNotNull(value, () -> "contract entry missing required key: " + key);
        return String.valueOf(value);
    }
}
