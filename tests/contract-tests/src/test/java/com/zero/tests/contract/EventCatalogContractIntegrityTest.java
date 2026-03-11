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
    void activeContractsReferenceExistingProtoMessageDefinitions() throws IOException {
        List<Map<String, Object>> contracts = support.loadCatalogContracts();
        Path catalogDir = support.eventCatalogPath().getParent();
        Path repoRoot = support.repoRoot();

        for (Map<String, Object> contract : contracts) {
            if (!ACTIVE_STATUS.equals(contract.get("status"))) {
                continue;
            }

            String eventName = asString(contract, "eventName");
            String protoPathValue = asString(contract, "protoPath");
            String protoMessage = asString(contract, "protoMessage");

            Path protoPath = catalogDir.resolve(protoPathValue).normalize();
            assertTrue(protoPath.startsWith(repoRoot),
                    () -> "protoPath for event " + eventName + " must resolve inside repository: " + protoPathValue);
            assertTrue(Files.exists(protoPath),
                    () -> "active event " + eventName + " references missing proto file: " + protoPath);

            assertProtoMessageDeclared(eventName, protoPath, protoMessage);
        }
    }

    private void assertProtoMessageDeclared(String eventName, Path protoPath, String protoMessage) throws IOException {
        int lastDot = protoMessage.lastIndexOf('.');
        assertTrue(lastDot > 0 && lastDot < protoMessage.length() - 1,
                () -> "protoMessage for event " + eventName + " must be fully qualified: " + protoMessage);

        String expectedPackage = protoMessage.substring(0, lastDot);
        String expectedMessage = protoMessage.substring(lastDot + 1);
        String protoText = support.protoText(protoPath);

        Pattern packagePattern = Pattern.compile("(?m)^\\s*package\\s+" + Pattern.quote(expectedPackage) + "\\s*;");
        Pattern messagePattern = Pattern.compile("(?m)^\\s*message\\s+" + Pattern.quote(expectedMessage) + "\\s*\\{");

        assertTrue(packagePattern.matcher(protoText).find(),
                () -> "proto package mismatch for event " + eventName + ": expected package " + expectedPackage
                        + " in " + protoPath);
        assertTrue(messagePattern.matcher(protoText).find(),
                () -> "proto message mismatch for event " + eventName + ": expected message " + expectedMessage
                        + " in " + protoPath);
    }

    private String asString(Map<String, Object> contract, String key) {
        Object value = contract.get(key);
        assertNotNull(value, () -> "contract entry missing required key: " + key);
        return String.valueOf(value);
    }
}
