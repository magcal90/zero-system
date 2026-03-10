package com.zero.tests.contract;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EnvelopeGovernanceContractTest {

    private static final Pattern ENVELOPE_PATH_PATTERN = Pattern.compile(
            "(?:\\.\\./\\.\\./\\.\\./)?common-proto/src/main/proto/com/zero/events/common/v1/\\w*Envelope\\.proto");
    private static final Pattern MESSAGE_EVENT_ENVELOPE_PATTERN =
            Pattern.compile("(?m)^\\s*message\\s+EventEnvelope\\s*\\{");
    private static final Pattern ENVELOPE_DECLARATION_PATTERN =
            Pattern.compile("\\b(class|record|interface)\\s+([A-Za-z0-9_]*Envelope[A-Za-z0-9_]*)\\b");
    private static final Pattern SCHEMA_REF_PATTERN = Pattern.compile("\\bschemaRef\\b");

    private final ContractTestSupport support = new ContractTestSupport();

    @Test
    void canonicalEnvelopeReferenceIsUniqueAndConsistentAcrossContractArtifacts() throws IOException {
        Path catalogPath = support.eventCatalogPath();
        Map<String, Object> catalog = support.loadYaml(catalogPath);
        Object envelopeSchema = catalog.get("envelopeSchema");
        assertNotNull(envelopeSchema, "event-catalog.yaml must define envelopeSchema");

        Path expectedCanonical = catalogPath.getParent().resolve(String.valueOf(envelopeSchema)).normalize();
        assertTrue(Files.exists(expectedCanonical),
                "expected canonical envelope does not exist: " + expectedCanonical);

        Path readmePath = support.repoRoot().resolve("docs/contracts/events/README.md");
        Path governancePath = support.repoRoot().resolve("docs/contracts/events/EVENT-GOVERNANCE.md");

        Set<Path> referencedEnvelopePaths = new LinkedHashSet<>();
        referencedEnvelopePaths.addAll(extractEnvelopeProtoRefs(readmePath));
        referencedEnvelopePaths.addAll(extractEnvelopeProtoRefs(governancePath));
        referencedEnvelopePaths.add(expectedCanonical);

        assertEquals(1, referencedEnvelopePaths.size(),
                "duplicate canonical definitions: expected exactly one canonical envelope "
                        + expectedCanonical + " but found " + toRepoRelativeList(referencedEnvelopePaths));

        String canonicalProto = Files.readString(expectedCanonical);
        Matcher messageMatcher = MESSAGE_EVENT_ENVELOPE_PATTERN.matcher(canonicalProto);
        int messageCount = 0;
        while (messageMatcher.find()) {
            messageCount++;
        }
        assertEquals(1, messageCount,
                "canonical envelope artifact must define exactly one EventEnvelope message: "
                        + toRepoRelative(expectedCanonical));

        Set<Path> alternateEnvelopeProtos = findAlternateEnvelopeProtoArtifacts(expectedCanonical);
        assertTrue(alternateEnvelopeProtos.isEmpty(),
                "deprecated artifact not marked: found additional envelope artifacts outside canonical source: "
                        + toRepoRelativeList(alternateEnvelopeProtos));
    }

    @Test
    void contractDocsDoNotIntroduceConflictingSchemaRefEnvelopePolicy() throws IOException {
        Path contractsDir = support.repoRoot().resolve("docs/contracts/events");
        Set<String> conflicts = new LinkedHashSet<>();
        try (var stream = Files.walk(contractsDir)) {
            List<Path> files = stream
                    .filter(Files::isRegularFile)
                    .filter(path -> path.toString().endsWith(".md") || path.toString().endsWith(".yaml"))
                    .toList();
            for (Path file : files) {
                List<String> lines = Files.readAllLines(file);
                for (int i = 0; i < lines.size(); i++) {
                    if (SCHEMA_REF_PATTERN.matcher(lines.get(i)).find()) {
                        conflicts.add(toRepoRelative(file) + ":" + (i + 1));
                    }
                }
            }
        }

        assertTrue(conflicts.isEmpty(),
                "envelope artifact consistency conflict: canonical protobuf envelope is expected; "
                        + "found schemaRef requirements in contract docs at " + String.join(", ", conflicts));
    }

    @Test
    void messagingModulesDoNotDeclareBespokeEnvelopeModels() throws IOException {
        Path repoRoot = support.repoRoot();
        Set<String> bespokeDeclarations = new LinkedHashSet<>();

        try (var stream = Files.walk(repoRoot)) {
            List<Path> messagingJavaFiles = stream
                    .filter(Files::isRegularFile)
                    .filter(path -> path.toString().endsWith(".java"))
                    .filter(path -> path.toString().contains("-messaging/src/main/java/"))
                    .toList();

            for (Path javaFile : messagingJavaFiles) {
                String content = Files.readString(javaFile);
                Matcher declMatcher = ENVELOPE_DECLARATION_PATTERN.matcher(content);
                while (declMatcher.find()) {
                    bespokeDeclarations.add(toRepoRelative(javaFile) + " -> " + declMatcher.group(2));
                }
            }
        }

        assertTrue(bespokeDeclarations.isEmpty(),
                "bespoke runtime envelope drift: expected canonical shared envelope "
                        + "common-proto/src/main/proto/com/zero/events/common/v1/EventEnvelope.proto but found "
                        + "custom envelope declarations in messaging modules: " + String.join(", ", bespokeDeclarations));
    }

    private Set<Path> extractEnvelopeProtoRefs(Path markdownFile) throws IOException {
        String text = Files.readString(markdownFile);
        Matcher matcher = ENVELOPE_PATH_PATTERN.matcher(text);
        Set<Path> refs = new LinkedHashSet<>();
        while (matcher.find()) {
            refs.add(support.repoRoot().resolve(matcher.group()).normalize());
        }
        return refs;
    }

    private Set<Path> findAlternateEnvelopeProtoArtifacts(Path canonicalEnvelopePath) throws IOException {
        Path protoEventsRoot = support.protoEventsRoot();
        if (!Files.exists(protoEventsRoot)) {
            return Set.of();
        }
        try (var stream = Files.walk(protoEventsRoot)) {
            return stream
                    .filter(Files::isRegularFile)
                    .filter(path -> path.toString().endsWith(".proto"))
                    .filter(path -> path.getFileName().toString().contains("Envelope"))
                    .filter(path -> !path.equals(canonicalEnvelopePath))
                    .collect(Collectors.toCollection(LinkedHashSet::new));
        }
    }

    private String toRepoRelative(Path path) {
        return support.repoRoot().relativize(path).toString();
    }

    private String toRepoRelativeList(Set<Path> paths) {
        return paths.stream()
                .map(this::toRepoRelative)
                .sorted()
                .collect(Collectors.joining(", "));
    }
}
