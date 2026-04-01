package com.zero.tests.contract;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class SettlementVectorsContractTest {

    private final ContractTestSupport support = new ContractTestSupport();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void settlementVectorsRespectRoundingAndBreakage() throws Exception {
        Path vectorsPath = support.repoRoot().resolve("docs/tests/settlement-vectors.json");
        Map<String, Object> root = objectMapper.readValue(vectorsPath.toFile(), new TypeReference<>() {
        });
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> vectors = (List<Map<String, Object>>) root.get("vectors");

        for (Map<String, Object> v : vectors) {
            int netPool = new BigDecimal(String.valueOf(v.get("netPool"))).intValueExact();
            int winningUnits = new BigDecimal(String.valueOf(v.get("winningUnits"))).intValueExact();
            int expectedDividend = new BigDecimal(String.valueOf(v.get("expectedDeclaredDividend"))).intValueExact();
            int expectedBreakage = new BigDecimal(String.valueOf(v.get("expectedBreakage"))).intValueExact();

            int declaredDividend = netPool / winningUnits;
            int breakage = netPool - (declaredDividend * winningUnits);

            assertThat(declaredDividend).as("declared dividend mismatch for " + v.get("betType")).isEqualTo(expectedDividend);
            assertThat(breakage).as("breakage mismatch for " + v.get("betType")).isEqualTo(expectedBreakage);
        }
    }
}

