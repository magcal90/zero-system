package com.zero.tests.contract;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RoundingPolicyContractTest {

    private final ContractTestSupport support = new ContractTestSupport();

    @Test
    void canonicalRoundingPolicyDocumentMustExistAndDeclareActiveRule() throws IOException {
        Path policy = support.repoRoot().resolve("docs/contracts/dividends/ROUNDING-POLICY.md");
        String text = Files.readString(policy);

        assertThat(text).contains("Status: active canonical policy");
        assertThat(text).contains("nearest `0.10` using `HALF_UP`");
        assertThat(text).contains("currency minor units");
        assertThat(text).doesNotContain("truncate to nearest $1");
    }

    @Test
    void serviceAndRulesDocsMustNotDeclareWholeDollarTruncation() throws IOException {
        List<Path> docs = List.of(
                support.repoRoot().resolve("docs/services/DIVIDEND-SERVICE.md"),
                support.repoRoot().resolve("docs/services/SETTLEMENT-SERVICE.md"),
                support.repoRoot().resolve("docs/services/COMMON-DOMAIN.md"),
                support.repoRoot().resolve("docs/rules/settlement/dividend-calculation-truth-table.md")
        );

        for (Path doc : docs) {
            String text = Files.readString(doc).toLowerCase();
            assertThat(text)
                    .as("legacy whole-dollar truncation wording in %s", doc)
                    .doesNotContain("truncate to nearest $1")
                    .doesNotContain("rounded down to nearest dollar")
                    .doesNotContain("floor payout")
                    .doesNotContain("floor dividend");
        }
    }
}
