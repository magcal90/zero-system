package com.zero.tests.contract;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertTrue;

class EventCatalogContractCoverageTest {

    private final ContractTestSupport support = new ContractTestSupport();

    @Test
    void activeCatalogContractsMustResolveToYamlContractFiles() throws IOException {
        Set<Path> referencedFiles = support.catalogContractPaths();
        Set<Path> missingFiles = referencedFiles.stream()
                .filter(path -> !Files.exists(path))
                .collect(Collectors.toCollection(LinkedHashSet::new));

        assertTrue(missingFiles.isEmpty(),
                () -> "catalog references missing YAML contract files: " + toRepoRelativeList(missingFiles));
    }

    @Test
    void activeCatalogEntriesMustHaveDistinctYamlContractFiles() throws IOException {
        Set<Path> referencedFiles = support.catalogContractPaths();
        assertTrue(!referencedFiles.isEmpty(), "catalog must reference at least one YAML contract file");
        assertTrue(referencedFiles.size() == support.catalogContractPaths().size(),
                "catalog contract file references must be distinct");
    }

    private String toRepoRelativeList(Set<Path> absolutePaths) {
        return absolutePaths.stream()
                .map(path -> support.repoRoot().relativize(path).toString())
                .sorted()
                .collect(Collectors.joining(", "));
    }
}
