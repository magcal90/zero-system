package com.zero.tests.contract;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertTrue;

class ProtoEventCatalogReverseCoverageTest {

    private static final String INTERNAL_ALLOWLIST_RESOURCE = "/internal-proto-events.txt";
    private static final String DOCUMENTED_EXCLUSION_RULE =
            "`common-proto` may contain additional message definitions that are not active integration contracts until cataloged.";

    private final ContractTestSupport support = new ContractTestSupport();

    @Test
    void publishableProtoPayloadsMustBeCatalogedUnlessExplicitlyInternal() throws IOException {
        Set<Path> publishableProtoFiles = support.discoverPublishableProtoPayloadFiles();
        Set<Path> catalogProtoPaths = support.catalogProtoPaths();
        Set<Path> internalAllowList = support.loadInternalProtoAllowList(INTERNAL_ALLOWLIST_RESOURCE);

        Set<Path> invalidInternalEntries = internalAllowList.stream()
                .filter(path -> !Files.exists(path))
                .collect(Collectors.toCollection(LinkedHashSet::new));
        assertTrue(invalidInternalEntries.isEmpty(),
                () -> "internal proto allowlist contains non-existent paths: "
                        + toRepoRelativeList(invalidInternalEntries));

        Set<Path> unsupportedInternalEntries = internalAllowList.stream()
                .filter(path -> !publishableProtoFiles.contains(path))
                .collect(Collectors.toCollection(LinkedHashSet::new));
        assertTrue(unsupportedInternalEntries.isEmpty(),
                () -> "internal proto allowlist contains entries outside publishable proto scan scope: "
                        + toRepoRelativeList(unsupportedInternalEntries));

        Set<Path> redundantInternalEntries = internalAllowList.stream()
                .filter(catalogProtoPaths::contains)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        assertTrue(redundantInternalEntries.isEmpty(),
                () -> "internal proto allowlist contains already-cataloged entries: "
                        + toRepoRelativeList(redundantInternalEntries));

        Set<Path> missingFromCatalog = publishableProtoFiles.stream()
                .filter(path -> !catalogProtoPaths.contains(path))
                .filter(path -> !internalAllowList.contains(path))
                .collect(Collectors.toCollection(LinkedHashSet::new));

        assertTrue(missingFromCatalog.isEmpty(),
                () -> "publishable proto payloads are missing event-catalog entries: "
                        + toRepoRelativeList(missingFromCatalog)
                        + ". Add them to docs/contracts/events/event-catalog.yaml or explicitly mark them internal "
                        + "in tests/contract-tests/src/test/resources/internal-proto-events.txt");
    }

    @Test
    void exclusionPolicyMustBeDocumentedInEventGovernance() throws IOException {
        Path governancePath = support.repoRoot().resolve("docs/contracts/events/EVENT-GOVERNANCE.md");
        String governance = Files.readString(governancePath);
        assertTrue(governance.contains(DOCUMENTED_EXCLUSION_RULE),
                () -> "reverse coverage exclusion policy is ambiguous: expected documented rule in "
                        + "docs/contracts/events/EVENT-GOVERNANCE.md: " + DOCUMENTED_EXCLUSION_RULE);
    }

    private String toRepoRelativeList(Set<Path> absolutePaths) {
        return absolutePaths.stream()
                .map(path -> support.repoRoot().relativize(path).toString())
                .sorted()
                .collect(Collectors.joining(", "));
    }
}
