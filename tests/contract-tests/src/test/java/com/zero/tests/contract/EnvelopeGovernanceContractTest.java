package com.zero.tests.contract;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EnvelopeGovernanceContractTest {

    private final ContractTestSupport support = new ContractTestSupport();

    @Test
    void canonicalEnvelopeReferenceIsUniqueAndConsistentAcrossContractArtifacts() throws IOException {
        Path catalogPath = support.eventCatalogPath();
        Map<String, Object> catalog = support.loadYaml(catalogPath);
        Object envelopeContract = catalog.get("envelopeContract");
        assertNotNull(envelopeContract, "event-catalog.yaml must define envelopeContract");

        Path expectedCanonical = catalogPath.getParent().resolve(String.valueOf(envelopeContract)).normalize();
        assertTrue(Files.exists(expectedCanonical), "expected canonical envelope does not exist: " + expectedCanonical);
        assertTrue(expectedCanonical.endsWith("event-envelope.yaml"),
                () -> "canonical envelope must resolve to event-envelope.yaml but was " + expectedCanonical);

        Path readmePath = support.repoRoot().resolve("docs/contracts/events/README.md");
        Path governancePath = support.repoRoot().resolve("docs/contracts/events/EVENT-GOVERNANCE.md");
        assertTrue(Files.readString(readmePath).contains("event-envelope.yaml"),
                "README.md must reference event-envelope.yaml as the canonical envelope contract");
        assertTrue(Files.readString(governancePath).contains("docs/contracts/events/*.yaml"),
                "EVENT-GOVERNANCE.md must describe YAML contract docs as canonical sources");
    }

    @Test
    void canonicalEnvelopeContractDeclaresRequiredCoreFields() throws IOException {
        Map<String, Object> envelope = support.loadYaml(support.eventEnvelopeContractPath());
        @SuppressWarnings("unchecked")
        Map<String, Object> fields = (Map<String, Object>) envelope.get("fields");
        assertNotNull(fields, "event-envelope.yaml must define fields");
        assertTrue(fields.containsKey("eventId"));
        assertTrue(fields.containsKey("eventType"));
        assertTrue(fields.containsKey("eventVersion"));
        assertTrue(fields.containsKey("occurredAt"));
        assertTrue(fields.containsKey("correlationId"));
        assertTrue(fields.containsKey("source"));
        assertTrue(fields.containsKey("payload"));
    }

    @Test
    void eventCatalogUsesJsonEnvelopeContractFormat() throws IOException {
        Map<String, Object> catalog = support.loadYaml(support.eventCatalogPath());
        assertTrue("json-envelope".equals(String.valueOf(catalog.get("contractFormat"))),
                "event catalog must declare json-envelope contractFormat");
    }
}
