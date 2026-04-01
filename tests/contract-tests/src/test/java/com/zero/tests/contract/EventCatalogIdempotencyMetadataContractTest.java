package com.zero.tests.contract;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class EventCatalogIdempotencyMetadataContractTest {

    private final ContractTestSupport support = new ContractTestSupport();

    @Test
    void activeCatalogContractsDeclareIdempotencyMetadata() throws Exception {
        List<Map<String, Object>> contracts = support.loadCatalogContracts();
        Set<String> missing = new LinkedHashSet<>();

        for (Map<String, Object> contract : contracts) {
            if (!"active".equals(String.valueOf(contract.get("status")))) {
                continue;
            }
            @SuppressWarnings("unchecked")
            Map<String, Object> idempotency = (Map<String, Object>) contract.get("idempotency");
            String key = idempotency == null ? null : String.valueOf(idempotency.get("key"));
            if (key == null || key.isBlank() || "null".equals(key)) {
                missing.add(String.valueOf(contract.get("eventName")));
            }
        }

        assertThat(missing.isEmpty()).as("active catalog events missing idempotency.key: " + missing).isTrue();
    }
}

