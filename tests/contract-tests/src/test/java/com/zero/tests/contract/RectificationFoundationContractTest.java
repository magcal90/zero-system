package com.zero.tests.contract;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class RectificationFoundationContractTest {

    private static final String OPTION_B_MODE = "COMPENSATING_DELTA_OPTION_B";

    private final ContractTestSupport support = new ContractTestSupport();

    @Test
    void raceResultCorrectedIsActiveWithRectificationModeOptionB() throws Exception {
        List<Map<String, Object>> contracts = support.loadCatalogContracts();
        Optional<Map<String, Object>> corrected = contracts.stream()
                .filter(contract -> "race-result-corrected".equals(String.valueOf(contract.get("eventName"))))
                .findFirst();

        assertThat(corrected.isPresent()).as("event catalog must include race-result-corrected contract").isTrue();
        Map<String, Object> contract = corrected.orElseThrow();
        assertThat(String.valueOf(contract.get("status"))).as("race-result-corrected must be active in RECT-002").isEqualTo("active");
        assertThat(String.valueOf(contract.get("rectificationMode"))).as("race-result-corrected must declare COMPENSATING_DELTA_OPTION_B mode").isEqualTo(OPTION_B_MODE);
    }

    @Test
    void correctionDocsDeclareBoundedActivationMode() throws Exception {
        assertFileContains(support.repoRoot().resolve("docs/services/DIVIDEND-SERVICE.md"),
                "RECT-002 mode: COMPENSATING_DELTA_OPTION_B");
        assertFileContains(support.repoRoot().resolve("docs/services/SETTLEMENT-SERVICE.md"),
                "RECT-002 mode: `COMPENSATING_DELTA_OPTION_B`");
        assertFileContains(support.repoRoot().resolve("docs/rules/settlement/rectification-and-dividend-versioning.md"),
                "RECT-002 Active Scope");
        assertFileContains(support.repoRoot().resolve("docs/rules/settlement/rectification-and-dividend-versioning.md"),
                "COMPENSATING_DELTA_OPTION_B");
    }

    @Test
    void channelBasedRectificationPolicyIsDocumented() throws Exception {
        Path settlementRule = support.repoRoot().resolve("docs/rules/settlement/rectification-and-dividend-versioning.md");
        assertFileContains(settlementRule, "Channel-based rectification policy (active)");
        assertFileContains(settlementRule, "Retail / cash payout");
        assertFileContains(settlementRule, "No negative recovery is performed against the bettor.");
        assertFileContains(settlementRule, "Remote / account wallet payout");
        assertFileContains(settlementRule, "If `delta < 0`: apply active wallet recovery policy.");

        Path walletRule = support.repoRoot().resolve("docs/rules/wallet/recovery-policy.md");
        assertFileContains(walletRule, "remote/account-wallet payouts");
        assertFileContains(walletRule, "Retail/cash payouts are final for bettor-facing funds");
    }

    @Test
    void adjustmentAndReceivableSpecsAreActiveAndActivationGated() throws Exception {
        assertActiveWithActivationBlock("docs/contracts/events/bet-adjustment-computed.yaml");
        assertActiveWithActivationBlock("docs/contracts/events/receivable-created.yaml");
        assertActiveWithActivationBlock("docs/contracts/events/receivable-reduced.yaml");
        assertActiveWithActivationBlock("docs/contracts/events/receivable-settled.yaml");
    }

    @Test
    void dividendDeclaredVersionLinkageContractIsExplicit() throws Exception {
        Path contractPath = support.repoRoot().resolve("docs/contracts/events/dividend-declared.yaml");
        Map<String, Object> spec = support.loadYaml(contractPath);
        assertThat(String.valueOf(spec.get("status"))).as("dividend-declared must be active").isEqualTo("active");
        assertThat(spec.get("fields")).as("dividend-declared fields section is required").isNotNull();
        assertFileContains(contractPath, "resultVersion");
        assertFileContains(contractPath, "dividendVersion");
        assertFileContains(contractPath, "previousDividendVersion");
        assertFileContains(contractPath, "raceId+poolId+dividendVersion");
    }

    @Test
    void betAdjustmentIdempotencyIdentityIsDeterministic() throws Exception {
        Path contractPath = support.repoRoot().resolve("docs/contracts/events/bet-adjustment-computed.yaml");
        assertFileContains(contractPath, "betId+poolId+fromDividendVersion+toDividendVersion");
    }

    private void assertActiveWithActivationBlock(String relativePath) throws IOException {
        Path path = support.repoRoot().resolve(relativePath);
        Map<String, Object> spec = support.loadYaml(path);
        assertThat(String.valueOf(spec.get("status"))).as(() -> relativePath + " must be status=active in RECT-002").isEqualTo("active");
        Object activation = spec.get("activation");
        assertThat(activation).as(() -> relativePath + " must include activation prerequisites").isNotNull();
        assertThat(activation).as(() -> relativePath + " activation must be a map").isInstanceOf(Map.class);
        Object requires = ((Map<?, ?>) activation).get("requires");
        assertThat(requires).as(() -> relativePath + " activation.requires must be a list").isInstanceOf(List.class);
        assertThat(((List<?>) requires).isEmpty()).as(() -> relativePath + " activation.requires must not be empty").isFalse();
    }

    private void assertFileContains(Path file, String token) throws IOException {
        String content = Files.readString(file);
        assertThat(content.contains(token)).as(() -> "expected token '" + token + "' in " + file).isTrue();
    }
}
