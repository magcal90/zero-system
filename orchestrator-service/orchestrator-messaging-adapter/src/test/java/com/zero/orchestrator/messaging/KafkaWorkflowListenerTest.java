package com.zero.orchestrator.messaging;

import tools.jackson.databind.ObjectMapper;
import com.zero.common.application.kafka.KafkaTopics;
import com.zero.orchestrator.application.service.WorkflowService;
import com.zero.orchestrator.domain.model.Workflow;
import com.zero.orchestrator.domain.model.WorkflowStatus;
import com.zero.orchestrator.domain.spi.WorkflowRepository;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class KafkaWorkflowListenerTest {

    private static final String EVENT_TYPE_ROLL_BET_PLACED = "roll-bet.placed.v1";
    private static final String EVENT_TYPE_ROLL_BET_PLACED_LEGACY = "roll-bet-placed";
    private static final String EVENT_TYPE_LEG_SETTLED = "leg.settled.v1";

    @Test
    void consumesRollBetPlacedFromCanonicalTopicAndStartsWorkflow() throws Exception {
        InMemoryWorkflowRepository repository = new InMemoryWorkflowRepository();
        WorkflowService workflowService = new WorkflowService(repository, events -> {
        });
        RecordingDeadLetterPublisher deadLetterPublisher = new RecordingDeadLetterPublisher();
        ObjectMapper mapper = JsonMapper.builder().findAndAddModules().build();
        KafkaWorkflowListener listener = new KafkaWorkflowListener(mapper, workflowService, deadLetterPublisher);

        UUID rollBetId = UUID.randomUUID();
        UUID betId = UUID.randomUUID();
        Map<String, Object> payload = Map.of(
                "rollBetId", rollBetId.toString(),
                "betId", betId.toString(),
                "accountId", "acct-1",
                "channel", "WEB",
                "totalLegs", 2,
                "legs", List.of(
                        Map.of("legNumber", 1, "poolId", "pool-1"),
                        Map.of("legNumber", 2, "poolId", "pool-2")
                ),
                "initialStake", Map.of("units", 10, "nanos", 0, "currencyCode", "SGD")
        );
        Map<String, Object> envelope = Map.of(
                "eventId", UUID.randomUUID().toString(),
                "eventType", EVENT_TYPE_ROLL_BET_PLACED,
                "eventVersion", "v1",
                "occurredAt", "2026-03-08T00:00:00Z",
                "producedAt", "2026-03-08T00:00:00Z",
                "source", "wagering-service",
                "correlationId", rollBetId.toString(),
                "partitionKey", rollBetId.toString(),
                "payload", payload
        );

        String message = mapper.writeValueAsString(envelope);
        listener.consumeWagering(message, new ConsumerRecord<>(KafkaTopics.WAGERING_EVENTS, 0, 0L, null, message));

        Workflow saved = repository.findById(rollBetId).orElseThrow();
        assertThat(saved.workflowId()).isEqualTo(rollBetId);
        assertThat(saved.betId()).isEqualTo(betId);
        assertThat(saved.totalLegs()).isEqualTo(2);
        assertThat(saved.status()).isEqualTo(WorkflowStatus.IN_PROGRESS);
    }

    @Test
    void consumesDebeziumSchemaPayloadWrappedEnvelope() throws Exception {
        InMemoryWorkflowRepository repository = new InMemoryWorkflowRepository();
        WorkflowService workflowService = new WorkflowService(repository, events -> {
        });
        RecordingDeadLetterPublisher deadLetterPublisher = new RecordingDeadLetterPublisher();
        ObjectMapper mapper = JsonMapper.builder().findAndAddModules().build();
        KafkaWorkflowListener listener = new KafkaWorkflowListener(mapper, workflowService, deadLetterPublisher);

        UUID rollBetId = UUID.randomUUID();
        UUID betId = UUID.randomUUID();
        Map<String, Object> envelope = envelope(rollBetId, betId, EVENT_TYPE_ROLL_BET_PLACED);
        Map<String, Object> wrapped = Map.of(
                "schema", Map.of("type", "struct"),
                "payload", envelope
        );
        String message = mapper.writeValueAsString(wrapped);

        listener.consumeWagering(message, new ConsumerRecord<>(KafkaTopics.WAGERING_EVENTS, 0, 0L, null, message));

        Workflow saved = repository.findById(rollBetId).orElseThrow();
        assertThat(saved.workflowId()).isEqualTo(rollBetId);
    }

    @Test
    void duplicateRollBetPlacedDoesNotDuplicateWorkflowProgression() throws Exception {
        InMemoryWorkflowRepository repository = new InMemoryWorkflowRepository();
        RecordingEventPublisher publisher = new RecordingEventPublisher();
        WorkflowService workflowService = new WorkflowService(repository, publisher);
        RecordingDeadLetterPublisher deadLetterPublisher = new RecordingDeadLetterPublisher();
        ObjectMapper mapper = JsonMapper.builder().findAndAddModules().build();
        KafkaWorkflowListener listener = new KafkaWorkflowListener(mapper, workflowService, deadLetterPublisher);

        UUID rollBetId = UUID.randomUUID();
        UUID betId = UUID.randomUUID();
        String message = mapper.writeValueAsString(envelope(rollBetId, betId, EVENT_TYPE_ROLL_BET_PLACED));

        listener.consumeWagering(message, new ConsumerRecord<>(KafkaTopics.WAGERING_EVENTS, 0, 0L, null, message));
        listener.consumeWagering(message, new ConsumerRecord<>(KafkaTopics.WAGERING_EVENTS, 0, 1L, null, message));

        assertThat(repository.storeSize()).isEqualTo(1);
        assertThat(publisher.publishedEvents()).hasSize(1);
    }

    @Test
    void consumesLegacyRollBetPlacedForCompatibility() throws Exception {
        InMemoryWorkflowRepository repository = new InMemoryWorkflowRepository();
        WorkflowService workflowService = new WorkflowService(repository, events -> {
        });
        RecordingDeadLetterPublisher deadLetterPublisher = new RecordingDeadLetterPublisher();
        ObjectMapper mapper = JsonMapper.builder().findAndAddModules().build();
        KafkaWorkflowListener listener = new KafkaWorkflowListener(mapper, workflowService, deadLetterPublisher);

        UUID rollBetId = UUID.randomUUID();
        UUID betId = UUID.randomUUID();
        String message = mapper.writeValueAsString(envelope(rollBetId, betId, EVENT_TYPE_ROLL_BET_PLACED_LEGACY));

        listener.consumeWagering(message, new ConsumerRecord<>(KafkaTopics.WAGERING_EVENTS, 0, 0L, null, message));

        Workflow saved = repository.findById(rollBetId).orElseThrow();
        assertThat(saved.workflowId()).isEqualTo(rollBetId);
    }

    @Test
    void canonicalizesNonUuidWorkflowAndBetIdsForCompatibility() throws Exception {
        InMemoryWorkflowRepository repository = new InMemoryWorkflowRepository();
        WorkflowService workflowService = new WorkflowService(repository, events -> {
        });
        RecordingDeadLetterPublisher deadLetterPublisher = new RecordingDeadLetterPublisher();
        ObjectMapper mapper = JsonMapper.builder().findAndAddModules().build();
        KafkaWorkflowListener listener = new KafkaWorkflowListener(mapper, workflowService, deadLetterPublisher);

        String rollBetId = "roll-ulid-01K4M8M2F4AS7S3F5Q8M6ZJ8Y3";
        String betId = "bet-ulid-01K4M8M2F4AS7S3F5Q8M6ZJ8Y4";
        Map<String, Object> payload = Map.of(
                "rollBetId", rollBetId,
                "betId", betId,
                "accountId", "acct-1",
                "channel", "WEB",
                "totalLegs", 2,
                "legs", List.of(
                        Map.of("legNumber", 1, "poolId", "pool-1"),
                        Map.of("legNumber", 2, "poolId", "pool-2")
                ),
                "initialStake", Map.of("units", 10, "nanos", 0, "currencyCode", "SGD")
        );
        Map<String, Object> envelope = Map.of(
                "eventId", UUID.randomUUID().toString(),
                "eventType", EVENT_TYPE_ROLL_BET_PLACED,
                "eventVersion", "v1",
                "occurredAt", "2026-03-08T00:00:00Z",
                "producedAt", "2026-03-08T00:00:00Z",
                "source", "wagering-service",
                "correlationId", rollBetId,
                "partitionKey", rollBetId,
                "payload", payload
        );

        String message = mapper.writeValueAsString(envelope);
        listener.consumeWagering(message, new ConsumerRecord<>(KafkaTopics.WAGERING_EVENTS, 0, 0L, null, message));

        UUID expectedWorkflowId = UUID.nameUUIDFromBytes(("rollBetId:" + rollBetId).getBytes(StandardCharsets.UTF_8));
        UUID expectedBetId = UUID.nameUUIDFromBytes(("betId:" + betId).getBytes(StandardCharsets.UTF_8));
        Workflow saved = repository.findById(expectedWorkflowId).orElseThrow();
        assertThat(saved.workflowId()).isEqualTo(expectedWorkflowId);
        assertThat(saved.betId()).isEqualTo(expectedBetId);
    }

    @Test
    void ignoresRollBetPlacedWithoutAccountId() throws Exception {
        InMemoryWorkflowRepository repository = new InMemoryWorkflowRepository();
        WorkflowService workflowService = new WorkflowService(repository, events -> {
        });
        RecordingDeadLetterPublisher deadLetterPublisher = new RecordingDeadLetterPublisher();
        ObjectMapper mapper = JsonMapper.builder().findAndAddModules().build();
        KafkaWorkflowListener listener = new KafkaWorkflowListener(mapper, workflowService, deadLetterPublisher);

        UUID rollBetId = UUID.randomUUID();
        UUID betId = UUID.randomUUID();
        Map<String, Object> invalid = new HashMap<>(envelope(rollBetId, betId, EVENT_TYPE_ROLL_BET_PLACED));
        @SuppressWarnings("unchecked")
        Map<String, Object> payload = new HashMap<>((Map<String, Object>) invalid.get("payload"));
        payload.remove("accountId");
        invalid.put("payload", payload);
        String message = mapper.writeValueAsString(invalid);

        listener.consumeWagering(message, new ConsumerRecord<>(KafkaTopics.WAGERING_EVENTS, 0, 0L, null, message));

        assertThat(repository.storeSize()).isZero();
        assertThat(deadLetterPublisher.published).isTrue();
        assertThat(deadLetterPublisher.lastErrorReason).isEqualTo("VALIDATION_ERROR");
    }

    @Test
    void ignoresRollBetPlacedWithMissingLegPoolMapping() throws Exception {
        InMemoryWorkflowRepository repository = new InMemoryWorkflowRepository();
        WorkflowService workflowService = new WorkflowService(repository, events -> {
        });
        RecordingDeadLetterPublisher deadLetterPublisher = new RecordingDeadLetterPublisher();
        ObjectMapper mapper = JsonMapper.builder().findAndAddModules().build();
        KafkaWorkflowListener listener = new KafkaWorkflowListener(mapper, workflowService, deadLetterPublisher);

        UUID rollBetId = UUID.randomUUID();
        UUID betId = UUID.randomUUID();
        Map<String, Object> invalid = new HashMap<>(envelope(rollBetId, betId, EVENT_TYPE_ROLL_BET_PLACED));
        @SuppressWarnings("unchecked")
        Map<String, Object> payload = new HashMap<>((Map<String, Object>) invalid.get("payload"));
        payload.put("legs", List.of(
                Map.of("legNumber", 1, "poolId", "pool-1"),
                Map.of("legNumber", 2)
        ));
        invalid.put("payload", payload);
        String message = mapper.writeValueAsString(invalid);

        listener.consumeWagering(message, new ConsumerRecord<>(KafkaTopics.WAGERING_EVENTS, 0, 0L, null, message));

        assertThat(repository.storeSize()).isZero();
        assertThat(deadLetterPublisher.published).isTrue();
        assertThat(deadLetterPublisher.lastErrorReason).isEqualTo("VALIDATION_ERROR");
    }

    @Test
    void ignoresNonRollBetEventsOnWageringTopic() throws Exception {
        InMemoryWorkflowRepository repository = new InMemoryWorkflowRepository();
        RecordingEventPublisher publisher = new RecordingEventPublisher();
        WorkflowService workflowService = new WorkflowService(repository, publisher);
        RecordingDeadLetterPublisher deadLetterPublisher = new RecordingDeadLetterPublisher();
        ObjectMapper mapper = JsonMapper.builder().findAndAddModules().build();
        KafkaWorkflowListener listener = new KafkaWorkflowListener(mapper, workflowService, deadLetterPublisher);

        UUID rollBetId = UUID.randomUUID();
        UUID betId = UUID.randomUUID();
        String message = mapper.writeValueAsString(envelope(rollBetId, betId, "betting.bet.placed.v1"));

        listener.consumeWagering(message, new ConsumerRecord<>(KafkaTopics.WAGERING_EVENTS, 0, 0L, null, message));

        assertThat(repository.storeSize()).isZero();
        assertThat(publisher.publishedEvents()).isEmpty();
    }

    @Test
    void consumesLegSettledFromSettlementTopicAndIgnoresPrematureFinalLegFlag() throws Exception {
        InMemoryWorkflowRepository repository = new InMemoryWorkflowRepository();
        RecordingEventPublisher publisher = new RecordingEventPublisher();
        WorkflowService workflowService = new WorkflowService(repository, publisher);
        RecordingDeadLetterPublisher deadLetterPublisher = new RecordingDeadLetterPublisher();
        ObjectMapper mapper = JsonMapper.builder().findAndAddModules().build();
        KafkaWorkflowListener listener = new KafkaWorkflowListener(mapper, workflowService, deadLetterPublisher);

        UUID rollBetId = UUID.randomUUID();
        UUID betId = UUID.randomUUID();
        String started = mapper.writeValueAsString(envelope(rollBetId, betId, EVENT_TYPE_ROLL_BET_PLACED));
        listener.consumeWagering(started, new ConsumerRecord<>(KafkaTopics.WAGERING_EVENTS, 0, 0L, null, started));

        Map<String, Object> settledPayload = Map.of(
                "workflowId", rollBetId.toString(),
                "betId", betId.toString(),
                "legNumber", 1,
                "outcome", "WIN",
                "finalLeg", true,
                "carryForwardAmount", 10,
                "payoutAmount", 12,
                "currency", "SGD"
        );
        Map<String, Object> settledEnvelope = Map.of(
                "eventId", UUID.randomUUID().toString(),
                "eventType", EVENT_TYPE_LEG_SETTLED,
                "eventVersion", "v1",
                "occurredAt", "2026-03-08T00:05:00Z",
                "producedAt", "2026-03-08T00:05:00Z",
                "source", "settlement-service",
                "correlationId", rollBetId.toString(),
                "partitionKey", rollBetId.toString(),
                "payload", settledPayload
        );
        String settled = mapper.writeValueAsString(settledEnvelope);
        listener.consumeSettlement(settled, new ConsumerRecord<>(KafkaTopics.SETTLEMENT_EVENTS, 0, 0L, null, settled));

        Workflow workflow = repository.findById(rollBetId).orElseThrow();
        assertThat(workflow.status()).isEqualTo(WorkflowStatus.WAITING_NEXT_LEG);
        assertThat(workflow.currentLeg()).isEqualTo(1);

        Map<String, Object> settledPayload2 = Map.of(
                "workflowId", rollBetId.toString(),
                "betId", betId.toString(),
                "legNumber", 2,
                "outcome", "WIN",
                "finalLeg", true,
                "carryForwardAmount", 10,
                "payoutAmount", 12,
                "currency", "SGD"
        );
        Map<String, Object> settledEnvelope2 = Map.of(
                "eventId", UUID.randomUUID().toString(),
                "eventType", EVENT_TYPE_LEG_SETTLED,
                "eventVersion", "v1",
                "occurredAt", "2026-03-08T00:06:00Z",
                "producedAt", "2026-03-08T00:06:00Z",
                "source", "settlement-service",
                "correlationId", rollBetId.toString(),
                "partitionKey", rollBetId.toString(),
                "payload", settledPayload2
        );
        String settled2 = mapper.writeValueAsString(settledEnvelope2);
        listener.consumeSettlement(settled2, new ConsumerRecord<>(KafkaTopics.SETTLEMENT_EVENTS, 0, 1L, null, settled2));

        Workflow completed = repository.findById(rollBetId).orElseThrow();
        assertThat(completed.status()).isEqualTo(WorkflowStatus.COMPLETED);
        assertThat(completed.currentLeg()).isEqualTo(2);
        assertThat(publisher.publishedEvents()).hasSize(3);
    }

    @Test
    void routesMalformedJsonToDeadLetter() {
        InMemoryWorkflowRepository repository = new InMemoryWorkflowRepository();
        WorkflowService workflowService = new WorkflowService(repository, events -> {
        });
        RecordingDeadLetterPublisher deadLetterPublisher = new RecordingDeadLetterPublisher();
        ObjectMapper mapper = JsonMapper.builder().findAndAddModules().build();
        KafkaWorkflowListener listener = new KafkaWorkflowListener(mapper, workflowService, deadLetterPublisher);

        String malformed = "{not-json";
        listener.consumeWagering(malformed, new ConsumerRecord<>(KafkaTopics.WAGERING_EVENTS, 0, 0L, null, malformed));

        assertThat(deadLetterPublisher.published).isTrue();
        assertThat(deadLetterPublisher.lastErrorReason).isEqualTo("DESERIALIZATION_ERROR");
        assertThat(deadLetterPublisher.lastRawMessage).isEqualTo(malformed);
    }

    @Test
    void routesOutOfOrderLegSettlementToDeadLetter() throws Exception {
        InMemoryWorkflowRepository repository = new InMemoryWorkflowRepository();
        RecordingEventPublisher publisher = new RecordingEventPublisher();
        WorkflowService workflowService = new WorkflowService(repository, publisher);
        RecordingDeadLetterPublisher deadLetterPublisher = new RecordingDeadLetterPublisher();
        ObjectMapper mapper = JsonMapper.builder().findAndAddModules().build();
        KafkaWorkflowListener listener = new KafkaWorkflowListener(mapper, workflowService, deadLetterPublisher);

        UUID rollBetId = UUID.randomUUID();
        UUID betId = UUID.randomUUID();
        String started = mapper.writeValueAsString(envelope(rollBetId, betId, EVENT_TYPE_ROLL_BET_PLACED));
        listener.consumeWagering(started, new ConsumerRecord<>(KafkaTopics.WAGERING_EVENTS, 0, 0L, null, started));
        deadLetterPublisher.reset();

        Map<String, Object> settledPayload = Map.of(
                "workflowId", rollBetId.toString(),
                "betId", betId.toString(),
                "legNumber", 2,
                "outcome", "WIN",
                "finalLeg", true,
                "carryForwardAmount", 10,
                "payoutAmount", 12,
                "currency", "SGD"
        );
        Map<String, Object> settledEnvelope = Map.of(
                "eventId", UUID.randomUUID().toString(),
                "eventType", EVENT_TYPE_LEG_SETTLED,
                "eventVersion", "v1",
                "occurredAt", "2026-03-08T00:05:00Z",
                "producedAt", "2026-03-08T00:05:00Z",
                "source", "settlement-service",
                "correlationId", rollBetId.toString(),
                "partitionKey", rollBetId.toString(),
                "payload", settledPayload
        );
        String settled = mapper.writeValueAsString(settledEnvelope);
        listener.consumeSettlement(settled, new ConsumerRecord<>(KafkaTopics.SETTLEMENT_EVENTS, 0, 0L, null, settled));

        Workflow workflow = repository.findById(rollBetId).orElseThrow();
        assertThat(workflow.currentLeg()).isEqualTo(0);
        assertThat(workflow.status()).isEqualTo(WorkflowStatus.IN_PROGRESS);
        assertThat(deadLetterPublisher.published).isTrue();
        assertThat(deadLetterPublisher.lastErrorReason).isEqualTo("PROCESSING_ERROR");
    }

    private Map<String, Object> envelope(UUID rollBetId, UUID betId, String eventType) {
        Map<String, Object> payload = Map.of(
                "rollBetId", rollBetId.toString(),
                "betId", betId.toString(),
                "accountId", "acct-1",
                "channel", "WEB",
                "totalLegs", 2,
                "legs", List.of(
                        Map.of("legNumber", 1, "poolId", "pool-1"),
                        Map.of("legNumber", 2, "poolId", "pool-2")
                ),
                "initialStake", Map.of("units", 10, "nanos", 0, "currencyCode", "SGD")
        );
        return Map.of(
                "eventId", UUID.randomUUID().toString(),
                "eventType", eventType,
                "eventVersion", "v1",
                "occurredAt", "2026-03-08T00:00:00Z",
                "producedAt", "2026-03-08T00:00:00Z",
                "source", "wagering-service",
                "correlationId", rollBetId.toString(),
                "partitionKey", rollBetId.toString(),
                "payload", payload
        );
    }

    private static final class InMemoryWorkflowRepository implements WorkflowRepository {
        private final Map<UUID, Workflow> store = new HashMap<>();

        @Override
        public Workflow save(Workflow workflow) {
            store.put(workflow.workflowId(), workflow);
            return workflow;
        }

        @Override
        public Optional<Workflow> findById(UUID workflowId) {
            return Optional.ofNullable(store.get(workflowId));
        }

        @Override
        public List<Workflow> findByStatus(WorkflowStatus status) {
            return store.values().stream().filter(w -> w.status() == status).toList();
        }

        @Override
        public List<Workflow> findTimedOutCandidates(Instant updatedBefore, int maxWorkflows) {
            return store.values().stream()
                    .filter(workflow -> workflow.updatedAt().isBefore(updatedBefore))
                    .sorted((left, right) -> left.updatedAt().compareTo(right.updatedAt()))
                    .limit(Math.max(1, maxWorkflows))
                    .toList();
        }

        @Override
        public boolean claimTimedOutCandidate(UUID workflowId,
                                              Instant expectedUpdatedAt,
                                              Instant updatedBefore,
                                              Instant claimedAt) {
            Workflow workflow = store.get(workflowId);
            if (workflow == null) {
                return false;
            }
            if (!workflow.updatedAt().equals(expectedUpdatedAt)) {
                return false;
            }
            return workflow.updatedAt().isBefore(updatedBefore);
        }

        int storeSize() {
            return store.size();
        }
    }

    private static final class RecordingEventPublisher implements com.zero.orchestrator.application.port.output.WorkflowEventPublisher {
        private final List<com.zero.orchestrator.domain.event.WorkflowDomainEvent> events = new java.util.ArrayList<>();

        @Override
        public void publishAll(List<com.zero.orchestrator.domain.event.WorkflowDomainEvent> events) {
            this.events.addAll(events);
        }

        List<com.zero.orchestrator.domain.event.WorkflowDomainEvent> publishedEvents() {
            return events;
        }
    }

    private static final class RecordingDeadLetterPublisher implements WorkflowEventDeadLetterPublisher {
        private boolean published;
        private String lastErrorReason = "";
        private String lastRawMessage = "";

        @Override
        public void publish(String rawMessage, ConsumerRecord<String, String> record, String errorReason, Throwable cause) {
            this.published = true;
            this.lastErrorReason = errorReason;
            this.lastRawMessage = rawMessage;
        }

        private void reset() {
            this.published = false;
            this.lastErrorReason = "";
            this.lastRawMessage = "";
        }
    }
}
