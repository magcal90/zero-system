package com.zero.tests.contract;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

class EventCatalogContractIntegrityTest {

    private static final Pattern TOPIC_PATTERN =
            Pattern.compile("^zero\\.[a-z0-9]+\\.(cmd|evt|pub)\\.v[1-9][0-9]*$");

    private static final String ACTIVE_STATUS = "active";

    private final ContractTestSupport support = new ContractTestSupport();

    @Test
    void eventCatalogHasUniqueEventNames() throws Exception {
        List<Map<String, Object>> contracts = support.loadCatalogContracts();
        assertThat(contracts).as("event catalog contracts must be defined").isNotNull();
        assertThat(contracts.isEmpty()).as("event catalog contracts must not be empty").isFalse();

        Set<String> seen = new HashSet<>();
        Set<String> duplicates = new HashSet<>();
        for (Map<String, Object> contract : contracts) {
            String eventName = asString(contract, "eventName");
            if (!seen.add(eventName)) {
                duplicates.add(eventName);
            }
        }
        assertThat(duplicates.isEmpty()).as("duplicate eventName entries found: " + duplicates).isTrue();
    }

    @Test
    void contractTopicsFollowCanonicalVersioningPattern() throws Exception {
        List<Map<String, Object>> contracts = support.loadCatalogContracts();
        for (Map<String, Object> contract : contracts) {
            String eventName = asString(contract, "eventName");
            String topic = asString(contract, "topic");
            assertThat(TOPIC_PATTERN.matcher(topic).matches()).as(() -> "topic for event " + eventName + " must match zero.<service>.<type>.vN but was: " + topic).isTrue();
        }
    }

    @Test
    void activeContractsReferenceExistingYamlContractDefinitions() throws Exception {
        List<Map<String, Object>> contracts = support.loadCatalogContracts();
        Path catalogDir = support.eventCatalogPath().getParent();

        for (Map<String, Object> contract : contracts) {
            if (!ACTIVE_STATUS.equals(contract.get("status"))) {
                continue;
            }

            String eventName = asString(contract, "eventName");
            String contractFile = asString(contract, "contractFile");

            Path contractPath = catalogDir.resolve(contractFile).normalize();
            assertThat(contractPath.startsWith(support.repoRoot())).as(() -> "contractFile for event " + eventName + " must resolve inside repository: " + contractFile).isTrue();
            assertThat(Files.exists(contractPath)).as(() -> "active event " + eventName + " references missing contract file: " + contractPath).isTrue();

            Map<String, Object> spec = support.loadYaml(contractPath);
            @SuppressWarnings("unchecked")
            Map<String, Object> canonical = (Map<String, Object>) spec.get("canonical");
            assertThat(canonical).as(() -> "contract file for " + eventName + " must define canonical block").isNotNull();
            assertThat(String.valueOf(canonical.get("eventName"))).as(() -> "canonical.eventName mismatch for " + eventName + " in " + contractPath).isEqualTo(eventName);
        }
    }

    private String asString(Map<String, Object> contract, String key) {
        Object value = contract.get(key);
        assertThat(value).as(() -> "contract entry missing required key: " + key).isNotNull();
        return String.valueOf(value);
    }
}
