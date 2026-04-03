package com.zero.notification.messaging;

import tools.jackson.databind.ObjectMapper;
import com.zero.common.application.kafka.KafkaTopics;
import com.zero.notification.application.port.in.command.ScheduleNotificationCommand;
import com.zero.notification.application.service.NotificationService;
import com.zero.notification.application.service.dispatch.NotificationDispatcher;
import com.zero.notification.domain.model.Notification;
import com.zero.notification.domain.model.NotificationChannel;
import com.zero.notification.domain.model.NotificationStatus;
import com.zero.notification.domain.spi.NotificationIdempotencyRepository;
import com.zero.notification.domain.spi.NotificationRepository;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class KafkaNotificationListenerTest {

    private static final String EVENT_TYPE_ROLL_BET_COMPLETED = "roll-bet.completed.v1";
    private static final String EVENT_TYPE_ROLL_BET_COMPLETED_LEGACY = "roll-bet-completed";
    private static final String EVENT_TYPE_SETTLEMENT_COMPLETED = "betting.settlement.completed.v1";

    @Test
    void consumesRollBetCompletedAndSchedulesNotifications() throws Exception {
        RecordingNotificationService notificationService = new RecordingNotificationService();
        NotificationChannelSettings settings = new NotificationChannelSettings(
                "email@example.com",
                "+6511111111",
                "https://example.com/hook"
        );
        ObjectMapper mapper = JsonMapper.builder().findAndAddModules().build();
        KafkaNotificationListener listener = new KafkaNotificationListener(mapper, notificationService, settings);

        UUID workflowId = UUID.randomUUID();
        Map<String, Object> payload = Map.of(
                "rollBetId", workflowId.toString(),
                "status", "WON"
        );
        Map<String, Object> envelope = Map.of(
                "eventId", UUID.randomUUID().toString(),
                "eventType", EVENT_TYPE_ROLL_BET_COMPLETED,
                "eventVersion", "v1",
                "occurredAt", "2026-03-08T00:10:00Z",
                "producedAt", "2026-03-08T00:10:01Z",
                "source", "orchestrator-service",
                "correlationId", workflowId.toString(),
                "partitionKey", workflowId.toString(),
                "payload", payload
        );

        String message = mapper.writeValueAsString(envelope);
        listener.consume(message, new ConsumerRecord<>(KafkaTopics.ORCHESTRATOR_EVENTS, 0, 0L, null, message));

        assertThat(notificationService.commands).hasSize(3);
        assertThat(notificationService.commands).allMatch(cmd -> cmd.workflowId().equals(workflowId));
    }

    @Test
    void duplicateRollBetCompletedEventIsDeduplicatedPerChannel() throws Exception {
        RecordingNotificationService notificationService = new RecordingNotificationService();
        NotificationChannelSettings settings = new NotificationChannelSettings(
                "email@example.com",
                "+6511111111",
                "https://example.com/hook"
        );
        ObjectMapper mapper = JsonMapper.builder().findAndAddModules().build();
        KafkaNotificationListener listener = new KafkaNotificationListener(mapper, notificationService, settings);

        UUID workflowId = UUID.randomUUID();
        String eventId = UUID.randomUUID().toString();
        Map<String, Object> payload = Map.of(
                "rollBetId", workflowId.toString(),
                "status", "ROLL_BET_FINAL_STATUS_WON"
        );
        Map<String, Object> envelope = Map.of(
                "eventId", eventId,
                "eventType", EVENT_TYPE_ROLL_BET_COMPLETED,
                "eventVersion", "v1",
                "occurredAt", "2026-03-08T00:10:00Z",
                "producedAt", "2026-03-08T00:10:01Z",
                "source", "orchestrator-service",
                "correlationId", workflowId.toString(),
                "partitionKey", workflowId.toString(),
                "payload", payload
        );

        String message = mapper.writeValueAsString(envelope);
        listener.consume(message, new ConsumerRecord<>(KafkaTopics.ORCHESTRATOR_EVENTS, 0, 0L, null, message));
        listener.consume(message, new ConsumerRecord<>(KafkaTopics.ORCHESTRATOR_EVENTS, 0, 1L, null, message));

        assertThat(notificationService.commands).hasSize(3);
    }

    @Test
    void duplicateRollBetCompletedEventIsDeduplicatedAcrossServiceRestart() throws Exception {
        InMemoryIdempotencyRepo idempotencyRepo = new InMemoryIdempotencyRepo();
        PersistingRepo notificationRepo = new PersistingRepo();
        NotificationService firstService = new NotificationService(
                notificationRepo,
                idempotencyRepo,
                events -> {
                },
                notification -> NotificationDispatcher.DispatchOutcome.success());
        NotificationService secondService = new NotificationService(
                notificationRepo,
                idempotencyRepo,
                events -> {
                },
                notification -> NotificationDispatcher.DispatchOutcome.success());

        NotificationChannelSettings settings = new NotificationChannelSettings(
                "email@example.com",
                "+6511111111",
                "https://example.com/hook"
        );
        ObjectMapper mapper = JsonMapper.builder().findAndAddModules().build();
        KafkaNotificationListener firstListener = new KafkaNotificationListener(mapper, firstService, settings);
        KafkaNotificationListener secondListener = new KafkaNotificationListener(mapper, secondService, settings);

        UUID workflowId = UUID.randomUUID();
        String eventId = UUID.randomUUID().toString();
        Map<String, Object> payload = Map.of(
                "rollBetId", workflowId.toString(),
                "status", "ROLL_BET_FINAL_STATUS_WON"
        );
        Map<String, Object> envelope = Map.of(
                "eventId", eventId,
                "eventType", EVENT_TYPE_ROLL_BET_COMPLETED,
                "eventVersion", "v1",
                "occurredAt", "2026-03-08T00:10:00Z",
                "producedAt", "2026-03-08T00:10:01Z",
                "source", "orchestrator-service",
                "correlationId", workflowId.toString(),
                "partitionKey", workflowId.toString(),
                "payload", payload
        );
        String message = mapper.writeValueAsString(envelope);

        firstListener.consume(message, new ConsumerRecord<>(KafkaTopics.ORCHESTRATOR_EVENTS, 0, 0L, null, message));
        secondListener.consume(message, new ConsumerRecord<>(KafkaTopics.ORCHESTRATOR_EVENTS, 0, 1L, null, message));

        assertThat(notificationRepo.store).hasSize(3);
        assertThat(idempotencyRepo.findByKey(eventId, NotificationChannel.EMAIL, "email@example.com"))
                .isPresent()
                .get()
                .extracting(NotificationIdempotencyRepository.IdempotencyRecord::duplicateCount)
                .isEqualTo(1);
    }

    @Test
    void consumesLegacyRollBetCompletedForCompatibility() throws Exception {
        RecordingNotificationService notificationService = new RecordingNotificationService();
        NotificationChannelSettings settings = new NotificationChannelSettings(
                "email@example.com",
                "+6511111111",
                "https://example.com/hook"
        );
        ObjectMapper mapper = JsonMapper.builder().findAndAddModules().build();
        KafkaNotificationListener listener = new KafkaNotificationListener(mapper, notificationService, settings);

        UUID workflowId = UUID.randomUUID();
        Map<String, Object> payload = Map.of(
                "rollBetId", workflowId.toString(),
                "status", "ROLL_BET_FINAL_STATUS_WON"
        );
        Map<String, Object> envelope = Map.of(
                "eventId", UUID.randomUUID().toString(),
                "eventType", EVENT_TYPE_ROLL_BET_COMPLETED_LEGACY,
                "eventVersion", "v1",
                "occurredAt", "2026-03-08T00:10:00Z",
                "producedAt", "2026-03-08T00:10:01Z",
                "source", "orchestrator-service",
                "correlationId", workflowId.toString(),
                "partitionKey", workflowId.toString(),
                "payload", payload
        );

        String message = mapper.writeValueAsString(envelope);
        listener.consume(message, new ConsumerRecord<>(KafkaTopics.ORCHESTRATOR_EVENTS, 0, 0L, null, message));

        assertThat(notificationService.commands).hasSize(3);
    }

    @Test
    void canonicalizesNonUuidWorkflowIdForRollBetNotifications() throws Exception {
        RecordingNotificationService notificationService = new RecordingNotificationService();
        NotificationChannelSettings settings = new NotificationChannelSettings(
                "email@example.com",
                "+6511111111",
                "https://example.com/hook"
        );
        ObjectMapper mapper = JsonMapper.builder().findAndAddModules().build();
        KafkaNotificationListener listener = new KafkaNotificationListener(mapper, notificationService, settings);

        String rollBetId = "roll-ulid-01K4M8M2F4AS7S3F5Q8M6ZJ8Y3";
        Map<String, Object> payload = Map.of(
                "rollBetId", rollBetId,
                "status", "WON"
        );
        Map<String, Object> envelope = Map.of(
                "eventId", UUID.randomUUID().toString(),
                "eventType", EVENT_TYPE_ROLL_BET_COMPLETED,
                "eventVersion", "v1",
                "occurredAt", "2026-03-08T00:10:00Z",
                "producedAt", "2026-03-08T00:10:01Z",
                "source", "orchestrator-service",
                "correlationId", rollBetId,
                "partitionKey", rollBetId,
                "payload", payload
        );

        String message = mapper.writeValueAsString(envelope);
        listener.consume(message, new ConsumerRecord<>(KafkaTopics.ORCHESTRATOR_EVENTS, 0, 0L, null, message));

        UUID expected = UUID.nameUUIDFromBytes(("workflow:" + rollBetId).getBytes(StandardCharsets.UTF_8));
        assertThat(notificationService.commands).hasSize(3);
        assertThat(notificationService.commands).allMatch(cmd -> cmd.workflowId().equals(expected));
    }

    @Test
    void consumesRollBetCompletedWithNonUuidWorkflowIdViaDeterministicCanonicalization() throws Exception {
        RecordingNotificationService notificationService = new RecordingNotificationService();
        NotificationChannelSettings settings = new NotificationChannelSettings(
                "email@example.com",
                "+6511111111",
                "https://example.com/hook"
        );
        ObjectMapper mapper = JsonMapper.builder().findAndAddModules().build();
        KafkaNotificationListener listener = new KafkaNotificationListener(mapper, notificationService, settings);

        String rollBetId = "01JTVY7KHT2Q7G5N4D8YQ4QW8N";
        UUID expectedCanonical = UUID.nameUUIDFromBytes(("workflow:" + rollBetId).getBytes(StandardCharsets.UTF_8));
        Map<String, Object> payload = Map.of(
                "rollBetId", rollBetId,
                "status", "ROLL_BET_FINAL_STATUS_WON"
        );
        Map<String, Object> envelope = Map.of(
                "eventId", UUID.randomUUID().toString(),
                "eventType", EVENT_TYPE_ROLL_BET_COMPLETED,
                "eventVersion", "v1",
                "occurredAt", "2026-03-08T00:10:00Z",
                "producedAt", "2026-03-08T00:10:01Z",
                "source", "orchestrator-service",
                "correlationId", rollBetId,
                "partitionKey", rollBetId,
                "payload", payload
        );

        String message = mapper.writeValueAsString(envelope);
        listener.consume(message, new ConsumerRecord<>(KafkaTopics.ORCHESTRATOR_EVENTS, 0, 0L, null, message));

        assertThat(notificationService.commands).hasSize(3);
        assertThat(notificationService.commands).allMatch(cmd -> cmd.workflowId().equals(expectedCanonical));
    }

    @Test
    void consumesRaceOpenedFromCanonicalEventTopic() throws Exception {
        RecordingNotificationService notificationService = new RecordingNotificationService();
        NotificationChannelSettings settings = new NotificationChannelSettings(
                "email@example.com",
                "+6511111111",
                "https://example.com/hook"
        );
        ObjectMapper mapper = JsonMapper.builder().findAndAddModules().build();
        KafkaNotificationListener listener = new KafkaNotificationListener(mapper, notificationService, settings);

        UUID raceId = UUID.randomUUID();
        Map<String, Object> payload = Map.of(
                "raceId", raceId.toString(),
                "meetingId", UUID.randomUUID().toString(),
                "raceNumber", 5,
                "poolIds", List.of(UUID.randomUUID().toString())
        );
        Map<String, Object> envelope = Map.of(
                "eventId", UUID.randomUUID().toString(),
                "eventType", "race.opened.v1",
                "eventVersion", "v1",
                "occurredAt", "2026-03-08T00:20:00Z",
                "producedAt", "2026-03-08T00:20:01Z",
                "source", "event-service",
                "correlationId", raceId.toString(),
                "partitionKey", raceId.toString(),
                "payload", payload
        );

        String message = mapper.writeValueAsString(envelope);
        listener.consume(message, new ConsumerRecord<>(KafkaTopics.EVENT_EVENTS, 0, 0L, null, message));

        assertThat(notificationService.commands).hasSize(1);
        assertThat(notificationService.commands.getFirst().workflowId()).isEqualTo(raceId);
        assertThat(notificationService.commands.getFirst().channel()).isEqualTo(com.zero.notification.domain.model.NotificationChannel.WEBHOOK);
    }

    @Test
    void consumesConnectWrappedRaceOpenedPayload() throws Exception {
        RecordingNotificationService notificationService = new RecordingNotificationService();
        NotificationChannelSettings settings = new NotificationChannelSettings(
                "email@example.com",
                "+6511111111",
                "https://example.com/hook"
        );
        ObjectMapper mapper = JsonMapper.builder().findAndAddModules().build();
        KafkaNotificationListener listener = new KafkaNotificationListener(mapper, notificationService, settings);

        UUID raceId = UUID.randomUUID();
        Map<String, Object> envelopePayload = Map.of(
                "eventId", UUID.randomUUID().toString(),
                "eventType", "race.opened.v1",
                "eventVersion", "v1",
                "occurredAt", "2026-03-08T00:20:00Z",
                "producedAt", "2026-03-08T00:20:01Z",
                "source", "event-service",
                "correlationId", raceId.toString(),
                "partitionKey", raceId.toString(),
                "payload", Map.of(
                        "raceId", raceId.toString(),
                        "meetingId", UUID.randomUUID().toString(),
                        "raceNumber", 5
                )
        );
        Map<String, Object> connectWrapped = Map.of(
                "schema", Map.of("type", "struct"),
                "payload", envelopePayload
        );

        String message = mapper.writeValueAsString(connectWrapped);
        listener.consume(message, new ConsumerRecord<>(KafkaTopics.EVENT_EVENTS, 0, 0L, null, message));

        assertThat(notificationService.commands).hasSize(1);
        assertThat(notificationService.commands.getFirst().workflowId()).isEqualTo(raceId);
    }

    @Test
    void consumesRaceResultPublishedFromCanonicalEventTopic() throws Exception {
        RecordingNotificationService notificationService = new RecordingNotificationService();
        NotificationChannelSettings settings = new NotificationChannelSettings(
                "email@example.com",
                "+6511111111",
                "https://example.com/hook"
        );
        ObjectMapper mapper = JsonMapper.builder().findAndAddModules().build();
        KafkaNotificationListener listener = new KafkaNotificationListener(mapper, notificationService, settings);

        UUID raceId = UUID.randomUUID();
        Map<String, Object> payload = Map.of(
                "raceId", raceId.toString(),
                "placings", List.of(Map.of("position", 1, "runnerNumber", "2", "deadHeat", false)),
                "publishedAt", "2026-03-08T00:25:00Z"
        );
        Map<String, Object> envelope = Map.of(
                "eventId", UUID.randomUUID().toString(),
                "eventType", "race.result.published.v1",
                "eventVersion", "v1",
                "occurredAt", "2026-03-08T00:25:01Z",
                "producedAt", "2026-03-08T00:25:02Z",
                "source", "event-service",
                "correlationId", raceId.toString(),
                "partitionKey", raceId.toString(),
                "payload", payload
        );

        String message = mapper.writeValueAsString(envelope);
        listener.consume(message, new ConsumerRecord<>(KafkaTopics.EVENT_EVENTS, 0, 0L, null, message));

        assertThat(notificationService.commands).hasSize(1);
        assertThat(notificationService.commands.getFirst().workflowId()).isEqualTo(raceId);
    }

    @Test
    void consumesRaceResultCorrectedFromCanonicalEventTopic() throws Exception {
        RecordingNotificationService notificationService = new RecordingNotificationService();
        NotificationChannelSettings settings = new NotificationChannelSettings(
                "email@example.com",
                "+6511111111",
                "https://example.com/hook"
        );
        ObjectMapper mapper = JsonMapper.builder().findAndAddModules().build();
        KafkaNotificationListener listener = new KafkaNotificationListener(mapper, notificationService, settings);

        UUID raceId = UUID.randomUUID();
        Map<String, Object> payload = Map.of(
                "raceId", raceId.toString(),
                "previousResultVersion", 1,
                "correctedResultVersion", 2,
                "placings", List.of(Map.of("position", 1, "runnerNumber", "5", "deadHeat", false)),
                "correctedAt", "2026-03-08T00:30:00Z"
        );
        Map<String, Object> envelope = Map.of(
                "eventId", UUID.randomUUID().toString(),
                "eventType", "race.result.corrected.v1",
                "eventVersion", "v1",
                "occurredAt", "2026-03-08T00:30:01Z",
                "producedAt", "2026-03-08T00:30:02Z",
                "source", "event-service",
                "correlationId", raceId.toString(),
                "partitionKey", raceId.toString(),
                "payload", payload
        );

        String message = mapper.writeValueAsString(envelope);
        listener.consume(message, new ConsumerRecord<>(KafkaTopics.EVENT_EVENTS, 0, 0L, null, message));

        assertThat(notificationService.commands).hasSize(1);
        assertThat(notificationService.commands.getFirst().workflowId()).isEqualTo(raceId);
        assertThat(notificationService.commands.getFirst().message()).contains("result corrected");
    }

    @Test
    void consumesSettlementCompletedFromSettlementTopic() throws Exception {
        RecordingNotificationService notificationService = new RecordingNotificationService();
        NotificationChannelSettings settings = new NotificationChannelSettings(
                "email@example.com",
                "+6511111111",
                "https://example.com/hook"
        );
        ObjectMapper mapper = JsonMapper.builder().findAndAddModules().build();
        KafkaNotificationListener listener = new KafkaNotificationListener(mapper, notificationService, settings);

        UUID settlementId = UUID.randomUUID();
        UUID poolId = UUID.randomUUID();
        Map<String, Object> payload = Map.of(
                "settlementId", settlementId.toString(),
                "poolId", poolId.toString(),
                "totalPayout", "245.50",
                "totalBets", 12,
                "status", "COMPLETED",
                "completedAt", "2026-03-08T00:35:00Z",
                "currency", "USD"
        );
        Map<String, Object> envelope = Map.of(
                "eventId", UUID.randomUUID().toString(),
                "eventType", EVENT_TYPE_SETTLEMENT_COMPLETED,
                "eventVersion", "v1",
                "occurredAt", "2026-03-08T00:35:01Z",
                "producedAt", "2026-03-08T00:35:02Z",
                "source", "settlement-service",
                "correlationId", settlementId.toString(),
                "partitionKey", poolId.toString(),
                "payload", payload
        );

        String message = mapper.writeValueAsString(envelope);
        listener.consume(message, new ConsumerRecord<>(KafkaTopics.SETTLEMENT_EVENTS, 0, 0L, null, message));

        assertThat(notificationService.commands).hasSize(1);
        assertThat(notificationService.commands.getFirst().workflowId()).isEqualTo(settlementId);
        assertThat(notificationService.commands.getFirst().channel()).isEqualTo(com.zero.notification.domain.model.NotificationChannel.WEBHOOK);
        assertThat(notificationService.commands.getFirst().message()).contains("Settlement").contains("completed");
    }

    private static final class RecordingNotificationService extends NotificationService {
        private final List<ScheduleNotificationCommand> commands = new ArrayList<>();

        private RecordingNotificationService() {
            super(new InMemoryRepo(),
                    new InMemoryIdempotencyRepo(),
                    events -> {
            }, notification -> NotificationDispatcher.DispatchOutcome.success());
        }

        @Override
        public Notification scheduleNotification(ScheduleNotificationCommand command) {
            commands.add(command);
            return null;
        }
    }

    private static final class InMemoryRepo implements NotificationRepository {
        @Override
        public Notification save(Notification notification) {
            return notification;
        }

        @Override
        public Optional<Notification> findById(UUID notificationId) {
            return Optional.empty();
        }

        @Override
        public List<Notification> findByStatus(NotificationStatus status) {
            return List.of();
        }
    }

    private static final class PersistingRepo implements NotificationRepository {
        private final Map<UUID, Notification> store = new java.util.LinkedHashMap<>();

        @Override
        public Notification save(Notification notification) {
            store.put(notification.notificationId(), notification);
            return notification;
        }

        @Override
        public Optional<Notification> findById(UUID notificationId) {
            return Optional.ofNullable(store.get(notificationId));
        }

        @Override
        public List<Notification> findByStatus(NotificationStatus status) {
            return store.values().stream().filter(notification -> notification.status() == status).toList();
        }
    }

    private static final class InMemoryIdempotencyRepo implements NotificationIdempotencyRepository {

        private final Map<String, IdempotencyRecord> store = new java.util.HashMap<>();

        @Override
        public boolean recordFirstTrigger(String eventId, NotificationChannel channel, String recipient, Instant observedAt) {
            Instant timestamp = observedAt == null ? Instant.now() : observedAt;
            String key = eventId + "|" + channel + "|" + recipient;
            IdempotencyRecord existing = store.get(key);
            if (existing == null) {
                store.put(key, new IdempotencyRecord(eventId, channel, recipient, timestamp, timestamp, 0));
                return true;
            }
            store.put(key, new IdempotencyRecord(eventId, channel, recipient, existing.firstSeenAt(), timestamp, existing.duplicateCount() + 1));
            return false;
        }

        @Override
        public Optional<IdempotencyRecord> findByKey(String eventId, NotificationChannel channel, String recipient) {
            return Optional.ofNullable(store.get(eventId + "|" + channel + "|" + recipient));
        }
    }
}
