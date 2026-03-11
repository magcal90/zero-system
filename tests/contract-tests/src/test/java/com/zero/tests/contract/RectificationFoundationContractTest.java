package com.zero.tests.contract;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RectificationFoundationContractTest {

    private static final String OPTION_B_MODE = "COMPENSATING_DELTA_OPTION_B";

    private final ContractTestSupport support = new ContractTestSupport();

    @Test
    void raceResultCorrectedIsActiveWithRectificationModeOptionB() throws IOException {
        List<Map<String, Object>> contracts = support.loadCatalogContracts();
        Optional<Map<String, Object>> corrected = contracts.stream()
                .filter(contract -> "race-result-corrected".equals(String.valueOf(contract.get("eventName"))))
                .findFirst();

        assertTrue(corrected.isPresent(), "event catalog must include race-result-corrected contract");
        Map<String, Object> contract = corrected.orElseThrow();
        assertEquals("active", String.valueOf(contract.get("status")),
                "race-result-corrected must be active in RECT-002");
        assertEquals(OPTION_B_MODE, String.valueOf(contract.get("rectificationMode")),
                "race-result-corrected must declare COMPENSATING_DELTA_OPTION_B mode");
    }

    @Test
    void correctionDocsDeclareBoundedActivationMode() throws IOException {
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
    void channelBasedRectificationPolicyIsDocumented() throws IOException {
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
    void adjustmentAndReceivableSpecsAreActiveAndActivationGated() throws IOException {
        assertActiveWithActivationBlock("docs/contracts/events/bet-adjustment-computed.yaml");
        assertActiveWithActivationBlock("docs/contracts/events/receivable-created.yaml");
        assertActiveWithActivationBlock("docs/contracts/events/receivable-reduced.yaml");
        assertActiveWithActivationBlock("docs/contracts/events/receivable-settled.yaml");
    }

    @Test
    void dividendDeclaredVersionLinkageContractIsExplicit() throws IOException {
        Path contractPath = support.repoRoot().resolve("docs/contracts/events/dividend-declared.yaml");
        Map<String, Object> spec = support.loadYaml(contractPath);
        assertEquals("active", String.valueOf(spec.get("status")),
                "dividend-declared must be active");
        assertNotNull(spec.get("fields"), "dividend-declared fields section is required");
        assertFileContains(contractPath, "resultVersion");
        assertFileContains(contractPath, "dividendVersion");
        assertFileContains(contractPath, "previousDividendVersion");
        assertFileContains(contractPath, "raceId+poolId+dividendVersion");

        Path protoPath = support.repoRoot().resolve(
                "common-proto/src/main/proto/com/zero/events/dividend/v1/DividendDeclared.proto");
        String proto = Files.readString(protoPath);
        assertTrue(proto.contains("result_version"), "DividendDeclared proto must include result_version");
        assertTrue(proto.contains("dividend_version"), "DividendDeclared proto must include dividend_version");
        assertTrue(proto.contains("previous_dividend_version"),
                "DividendDeclared proto must include previous_dividend_version");
    }

    @Test
    void betAdjustmentIdempotencyIdentityIsDeterministic() throws IOException {
        Path contractPath = support.repoRoot().resolve("docs/contracts/events/bet-adjustment-computed.yaml");
        assertFileContains(contractPath, "betId+poolId+fromDividendVersion+toDividendVersion");
    }

    private void assertActiveWithActivationBlock(String relativePath) throws IOException {
        Path path = support.repoRoot().resolve(relativePath);
        Map<String, Object> spec = support.loadYaml(path);
        assertEquals("active", String.valueOf(spec.get("status")),
                () -> relativePath + " must be status=active in RECT-002");
        Object activation = spec.get("activation");
        assertNotNull(activation, () -> relativePath + " must include activation prerequisites");
        assertTrue(activation instanceof Map<?, ?>, () -> relativePath + " activation must be a map");
        Object requires = ((Map<?, ?>) activation).get("requires");
        assertTrue(requires instanceof List<?>, () -> relativePath + " activation.requires must be a list");
        assertFalse(((List<?>) requires).isEmpty(),
                () -> relativePath + " activation.requires must not be empty");
    }

    private void assertFileContains(Path file, String token) throws IOException {
        String content = Files.readString(file);
        assertTrue(content.contains(token), () -> "expected token '" + token + "' in " + file);
    }
}
