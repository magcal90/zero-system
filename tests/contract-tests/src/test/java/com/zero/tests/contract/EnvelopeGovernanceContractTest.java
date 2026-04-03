package com.zero.tests.contract;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class EnvelopeGovernanceContractTest {

    private final ContractTestSupport support = new ContractTestSupport();

    @Test
    void canonicalEnvelopeReferenceIsUniqueAndConsistentAcrossContractArtifacts() throws Exception {
        Path catalogPath = support.eventCatalogPath();
        Map<String, Object> catalog = support.loadYaml(catalogPath);
        Object envelopeContract = catalog.get("envelopeContract");
        assertThat(envelopeContract).as("event-catalog.yaml must define envelopeContract").isNotNull();

        Path expectedCanonical = catalogPath.getParent().resolve(String.valueOf(envelopeContract)).normalize();
        assertThat(Files.exists(expectedCanonical)).as("expected canonical envelope does not exist: " + expectedCanonical).isTrue();
        assertThat(expectedCanonical.endsWith("event-envelope.yaml")).as(() -> "canonical envelope must resolve to event-envelope.yaml but was " + expectedCanonical).isTrue();

        Path readmePath = support.repoRoot().resolve("docs/contracts/events/README.md");
        Path governancePath = support.repoRoot().resolve("docs/contracts/events/EVENT-GOVERNANCE.md");
        assertThat(Files.readString(readmePath).contains("event-envelope.yaml")).as("README.md must reference event-envelope.yaml as the canonical envelope contract").isTrue();
        assertThat(Files.readString(governancePath).contains("docs/contracts/events/*.yaml")).as("EVENT-GOVERNANCE.md must describe YAML contract docs as canonical sources").isTrue();
    }

    @Test
    void canonicalEnvelopeContractDeclaresRequiredCoreFields() throws Exception {
        Map<String, Object> envelope = support.loadYaml(support.eventEnvelopeContractPath());
        @SuppressWarnings("unchecked")
        Map<String, Object> fields = (Map<String, Object>) envelope.get("fields");
        assertThat(fields).as("event-envelope.yaml must define fields").isNotNull();
        assertThat(fields.containsKey("eventId")).isTrue();
        assertThat(fields.containsKey("eventType")).isTrue();
        assertThat(fields.containsKey("eventVersion")).isTrue();
        assertThat(fields.containsKey("occurredAt")).isTrue();
        assertThat(fields.containsKey("correlationId")).isTrue();
        assertThat(fields.containsKey("source")).isTrue();
        assertThat(fields.containsKey("payload")).isTrue();
    }

    @Test
    void eventCatalogUsesJsonEnvelopeContractFormat() throws Exception {
        Map<String, Object> catalog = support.loadYaml(support.eventCatalogPath());
        assertThat(String.valueOf(catalog.get("contractFormat"))).as("event catalog must declare json-envelope contractFormat").isEqualTo("json-envelope");
    }
}
