package com.zero.tests.contract;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RectificationActivationPrerequisitesContractTest {

    private static final String GROUP = "rectification-v1";
    private static final String STATUS_ACTIVE = "active";
    private static final String STATUS_PLANNED = "planned";
    private static final String MODE_NO_OP = "NO_OP_UNTIL_ACTIVE_CORRECTION_CONTRACTS";
    private static final String MODE_OPTION_B = "COMPENSATING_DELTA_OPTION_B";

    private static final Set<String> REQUIRED_EVENTS = Set.of(
            "race-result-corrected",
            "bet-adjustment-computed",
            "receivable-created",
            "receivable-reduced",
            "receivable-settled"
    );

    private final ContractTestSupport support = new ContractTestSupport();

    @Test
    void rectificationContractSetExistsWithYamlContracts() throws IOException {
        List<Map<String, Object>> contracts = support.loadCatalogContracts();
        Map<String, Map<String, Object>> byName = new LinkedHashMap<>();
        for (Map<String, Object> contract : contracts) {
            byName.put(String.valueOf(contract.get("eventName")), contract);
        }

        Set<String> missing = new LinkedHashSet<>();
        for (String eventName : REQUIRED_EVENTS) {
            Map<String, Object> contract = byName.get(eventName);
            if (contract == null) {
                missing.add(eventName);
                continue;
            }
            assertEquals(GROUP, String.valueOf(contract.get("activationGroup")),
                    () -> eventName + " must be in activationGroup " + GROUP);
            assertYamlContractResolves(eventName, contract);

            String status = String.valueOf(contract.get("status"));
            assertTrue(STATUS_PLANNED.equals(status) || STATUS_ACTIVE.equals(status),
                    () -> eventName + " must be planned or active, but was " + status);
        }

        assertTrue(missing.isEmpty(),
                () -> "missing required rectification contract entries: " + missing);
    }

    @Test
    void rectificationActivationCannotBePartialOrModeInconsistent() throws IOException {
        List<Map<String, Object>> contracts = support.loadCatalogContracts();
        Map<String, Map<String, Object>> byName = new LinkedHashMap<>();
        for (Map<String, Object> contract : contracts) {
            byName.put(String.valueOf(contract.get("eventName")), contract);
        }

        int activeCount = 0;
        for (String eventName : REQUIRED_EVENTS) {
            Map<String, Object> contract = byName.get(eventName);
            assertNotNull(contract, "missing required rectification event: " + eventName);
            if (STATUS_ACTIVE.equals(String.valueOf(contract.get("status")))) {
                activeCount++;
            }
        }

        assertTrue(activeCount == 0 || activeCount == REQUIRED_EVENTS.size(),
                "rectification contracts must be activated together; active count=" + activeCount);

        Map<String, Object> raceCorrected = byName.get("race-result-corrected");
        String mode = String.valueOf(raceCorrected.get("rectificationMode"));
        assertTrue(MODE_NO_OP.equals(mode) || MODE_OPTION_B.equals(mode),
                () -> "race-result-corrected rectificationMode must be one of [" + MODE_NO_OP + ", " + MODE_OPTION_B + "]");

        if (MODE_NO_OP.equals(mode)) {
            assertEquals(0, activeCount,
                    "NO_OP mode requires all rectification contracts to remain non-active");
        }

        if (activeCount == REQUIRED_EVENTS.size()) {
            assertEquals(MODE_OPTION_B, mode,
                    "full rectification activation requires COMPENSATING_DELTA_OPTION_B mode");
        }
    }

    @Test
    void raceResultCorrectedDeclaresDependentContractSet() throws IOException {
        List<Map<String, Object>> contracts = support.loadCatalogContracts();
        Map<String, Object> raceCorrected = contracts.stream()
                .filter(contract -> "race-result-corrected".equals(String.valueOf(contract.get("eventName"))))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("race-result-corrected entry missing"));

        Object activationRequires = raceCorrected.get("activationRequires");
        assertNotNull(activationRequires, "race-result-corrected must define activationRequires");
        assertTrue(activationRequires instanceof List<?> list, "activationRequires must be a list");

        Set<String> expected = Set.of(
                "bet-adjustment-computed",
                "receivable-created",
                "receivable-reduced",
                "receivable-settled"
        );
        Set<String> actual = new LinkedHashSet<>();
        for (Object item : (List<?>) activationRequires) {
            actual.add(String.valueOf(item));
        }
        assertEquals(expected, actual, "activationRequires mismatch for race-result-corrected");
    }

    private void assertYamlContractResolves(String eventName, Map<String, Object> contract) throws IOException {
        String contractFile = String.valueOf(contract.get("contractFile"));
        Path catalogDir = support.eventCatalogPath().getParent();
        Path contractPath = catalogDir.resolve(contractFile).normalize();

        assertTrue(contractPath.startsWith(support.repoRoot()),
                () -> "contractFile for " + eventName + " must resolve inside repository");
        assertTrue(Files.exists(contractPath),
                () -> "contractFile for " + eventName + " does not exist: " + contractPath);
    }
}
