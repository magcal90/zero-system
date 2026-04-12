package com.zero.tests.contract;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

class RoundingPolicyContractTest {

    private final ContractTestSupport support = new ContractTestSupport();

    @Test
    void canonicalRoundingPolicyDocumentMustExistAndDeclareActiveRule() throws Exception {
        Path policy = support.repoRoot().resolve("docs/contracts/dividends/ROUNDING-POLICY.md");
        String text = Files.readString(policy);

        assertThat(text).contains("Status: active canonical policy");
        assertThat(text).contains("rounded down to the nearest whole dollar");
        assertThat(text).contains("No nearest `0.10` policy is active");
    }

    @Test
    void serviceAndRulesDocsMustDeclareWholeDollarTruncation() throws Exception {
        List<Path> docs = List.of(
                support.repoRoot().resolve("docs/services/DIVIDEND-SERVICE.md"),
                support.repoRoot().resolve("docs/services/SETTLEMENT-SERVICE.md"),
                support.repoRoot().resolve("docs/services/COMMON-DOMAIN.md"),
                support.repoRoot().resolve("docs/rules/settlement/dividend-calculation-truth-table.md")
        );

        for (Path doc : docs) {
            String text = Files.readString(doc).toLowerCase(Locale.ROOT);
            assertThat(text)
                    .as("whole-dollar truncation wording in %s", doc)
                    .containsAnyOf(
                            "rounded down to the nearest whole dollar",
                            "round down to nearest whole dollar",
                            "truncate down to nearest dollar",
                            "truncated to the nearest whole dollar"
                    );
        }
    }
}
