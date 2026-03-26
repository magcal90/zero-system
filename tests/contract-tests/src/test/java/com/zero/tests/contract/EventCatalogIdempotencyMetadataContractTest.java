package com.zero.tests.contract;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertTrue;

class EventCatalogIdempotencyMetadataContractTest {

    private final ContractTestSupport support = new ContractTestSupport();

    @Test
    void activeCatalogContractsDeclareIdempotencyMetadata() throws IOException {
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

        assertTrue(missing.isEmpty(), "active catalog events missing idempotency.key: " + missing);
    }
}

