package com.zero.tests.contract;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

class EventCatalogContractCoverageTest {

    private final ContractTestSupport support = new ContractTestSupport();

    @Test
    void activeCatalogContractsMustResolveToYamlContractFiles() throws Exception {
        Set<Path> referencedFiles = support.catalogContractPaths();
        Set<Path> missingFiles = referencedFiles.stream()
                .filter(path -> !Files.exists(path))
                .collect(Collectors.toCollection(LinkedHashSet::new));

        assertThat(missingFiles.isEmpty()).as(() -> "catalog references missing YAML contract files: " + toRepoRelativeList(missingFiles)).isTrue();
    }

    @Test
    void activeCatalogEntriesMustHaveDistinctYamlContractFiles() throws Exception {
        Set<Path> referencedFiles = support.catalogContractPaths();
        assertThat(referencedFiles.isEmpty()).as("catalog must reference at least one YAML contract file").isFalse();
        assertThat(support.catalogContractPaths().size()).as("catalog contract file references must be distinct").isEqualTo(referencedFiles.size());
    }

    private String toRepoRelativeList(Set<Path> absolutePaths) {
        return absolutePaths.stream()
                .map(path -> support.repoRoot().relativize(path).toString())
                .sorted()
                .collect(Collectors.joining(", "));
    }
}
