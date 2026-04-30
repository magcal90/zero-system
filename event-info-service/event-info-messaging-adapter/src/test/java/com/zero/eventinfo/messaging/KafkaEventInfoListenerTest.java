package com.zero.eventinfo.messaging;

import tools.jackson.databind.json.JsonMapper;
import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.eventinfo.application.service.RaceProjectionService;
import com.zero.eventinfo.domain.model.RacePhase;
import com.zero.eventinfo.domain.model.RaceView;
import com.zero.eventinfo.domain.spi.RaceViewRepository;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class KafkaEventInfoListenerTest {

    private final InMemoryRaceViewRepository repository = new InMemoryRaceViewRepository();
    private final RaceProjectionService raceProjectionService = new RaceProjectionService(repository);
    private final KafkaEventInfoListener listener =
            new KafkaEventInfoListener(
                    JsonMapper.builder().findAndAddModules().build(),
                    raceProjectionService,
                    new EnvelopeValidator(),
                    new PayloadValidator()
            );

    @Test
    void consumesCanonicalEnvelopeAndDispatchesRaceOpenedProjection() {
        UUID raceId = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
        String message = """
                {
                  "eventId":"11111111-1111-1111-1111-111111111111",
                  "eventType":"race.opened.v1",
                  "eventVersion":"v1",
                  "occurredAt":"2025-01-15T09:55:00Z",
                  "source":"event-service",
                  "correlationId":"corr-1",
                  "payload":{
                    "raceId":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa",
                    "meetingId":"bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb",
                    "raceNumber":5,
                    "scheduledStart":"2025-01-15T10:00:00Z",
                    "openedAt":"2025-01-15T09:55:00Z"
                  }
                }
                """;

        listener.consume(message, new ConsumerRecord<>("zero.event.evt.v1", 0, 0L, "k", message));

        RaceView view = repository.findById(raceId).orElseThrow();
        assertThat(view.raceNumber()).isEqualTo(5);
        assertThat(view.phase()).isEqualTo(RacePhase.OPEN);
        assertThat(view.updatedAt()).isEqualTo(Instant.parse("2025-01-15T09:55:00Z"));
    }

    @Test
    void consumesDebeziumWrappedEnvelopeAndDispatchesRaceOpenedProjection() {
        UUID raceId = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
        String message = """
                {
                  "schema":{"type":"struct"},
                  "payload":{
                    "eventId":"11111111-1111-1111-1111-111111111111",
                    "eventType":"race.opened.v1",
                    "eventVersion":"v1",
                    "occurredAt":"2025-01-15T09:55:00Z",
                    "source":"event-service",
                    "correlationId":"corr-1",
                    "payload":{
                      "raceId":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa",
                      "meetingId":"bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb",
                      "raceNumber":5,
                      "scheduledStart":"2025-01-15T10:00:00Z",
                      "openedAt":"2025-01-15T09:55:00Z"
                    }
                  }
                }
                """;

        listener.consume(message, new ConsumerRecord<>("zero.event.evt.v1", 0, 0L, "k", message));

        RaceView view = repository.findById(raceId).orElseThrow();
        assertThat(view.raceNumber()).isEqualTo(5);
        assertThat(view.phase()).isEqualTo(RacePhase.OPEN);
        assertThat(view.updatedAt()).isEqualTo(Instant.parse("2025-01-15T09:55:00Z"));
    }

    @Test
    void duplicateSettlementCompletedDoesNotDoubleCountPayout() {
        UUID raceId = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
        UUID poolId = UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc");

        String raceOpened = """
                {
                  "eventId":"11111111-1111-1111-1111-111111111111",
                  "eventType":"race.opened.v1",
                  "eventVersion":"v1",
                  "occurredAt":"2025-01-15T09:55:00Z",
                  "source":"event-service",
                  "correlationId":"corr-1",
                  "payload":{
                    "raceId":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa",
                    "meetingId":"bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb",
                    "raceNumber":5,
                    "poolIds":["cccccccc-cccc-cccc-cccc-cccccccccccc"],
                    "scheduledStart":"2025-01-15T10:00:00Z",
                    "openedAt":"2025-01-15T09:55:00Z"
                  }
                }
                """;
        String settlementCompleted = """
                {
                  "eventId":"22222222-2222-2222-2222-222222222222",
                  "eventType":"betting.settlement.completed.v1",
                  "eventVersion":"v1",
                  "occurredAt":"2025-01-15T10:10:00Z",
                  "source":"settlement-service",
                  "correlationId":"corr-2",
                  "payload":{
                    "settlementId":"settlement-1",
                    "poolId":"cccccccc-cccc-cccc-cccc-cccccccccccc",
                    "totalPayout":12.34,
                    "totalBets":10,
                    "status":"COMPLETED",
                    "completedAt":"2025-01-15T10:10:00Z",
                    "currency":"HKD"
                  }
                }
                """;

        listener.consume(raceOpened, new ConsumerRecord<>("zero.event.evt.v1", 0, 0L, "k", raceOpened));
        listener.consume(settlementCompleted, new ConsumerRecord<>("zero.settlement.evt.v1", 0, 0L, "k", settlementCompleted));
        listener.consume(settlementCompleted, new ConsumerRecord<>("zero.settlement.evt.v1", 0, 1L, "k", settlementCompleted));

        RaceView view = repository.findById(raceId).orElseThrow();
        assertThat(view.pool(poolId)).isNotNull();
        assertThat(view.totalPayoutCents()).isEqualTo(1234L);
    }

    @Test
    void poolActivatedCreatesPoolBindingForSettlementProjection() {
        UUID raceId = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
        UUID poolId = UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc");

        String raceOpened = """
                {
                  "eventId":"11111111-1111-1111-1111-111111111111",
                  "eventType":"race.opened.v1",
                  "eventVersion":"v1",
                  "occurredAt":"2025-01-15T09:55:00Z",
                  "source":"event-service",
                  "correlationId":"corr-1",
                  "payload":{
                    "raceId":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa",
                    "meetingId":"bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb",
                    "raceNumber":5,
                    "scheduledStart":"2025-01-15T10:00:00Z",
                    "openedAt":"2025-01-15T09:55:00Z"
                  }
                }
                """;
        String raceClosed = """
                {
                  "eventId":"11111111-1111-1111-1111-111111111112",
                  "eventType":"race.closed.v1",
                  "eventVersion":"v1",
                  "occurredAt":"2025-01-15T10:10:00Z",
                  "source":"event-service",
                  "correlationId":"corr-1",
                  "payload":{
                    "raceId":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa",
                    "poolIds":["cccccccc-cccc-cccc-cccc-cccccccccccc"],
                    "closedAt":"2025-01-15T10:10:00Z",
                    "closureReason":"RACE_CLOSED"
                  }
                }
                """;
        String poolActivated = """
                {
                  "eventId":"11111111-1111-1111-1111-111111111113",
                  "eventType":"pool.activated.v1",
                  "eventVersion":"v1",
                  "occurredAt":"2025-01-15T09:56:00Z",
                  "source":"pool-service",
                  "correlationId":"corr-1",
                  "payload":{
                    "poolId":"cccccccc-cccc-cccc-cccc-cccccccccccc",
                    "raceId":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa",
                    "poolCode":"WIN",
                    "activatedAt":"2025-01-15T09:56:00Z"
                  }
                }
                """;
        String settlementCompleted = """
                {
                  "eventId":"22222222-2222-2222-2222-222222222222",
                  "eventType":"betting.settlement.completed.v1",
                  "eventVersion":"v1",
                  "occurredAt":"2025-01-15T10:10:00Z",
                  "source":"settlement-service",
                  "correlationId":"corr-2",
                  "payload":{
                    "settlementId":"settlement-1",
                    "poolId":"cccccccc-cccc-cccc-cccc-cccccccccccc",
                    "totalPayout":12.34,
                    "totalBets":10,
                    "status":"COMPLETED",
                    "completedAt":"2025-01-15T10:10:00Z",
                    "currency":"HKD"
                  }
                }
                """;

        listener.consume(raceOpened, new ConsumerRecord<>("zero.event.evt.v1", 0, 0L, "k", raceOpened));
        listener.consume(poolActivated, new ConsumerRecord<>("zero.pool.evt.v1", 0, 0L, "k", poolActivated));
        listener.consume(raceClosed, new ConsumerRecord<>("zero.event.evt.v1", 0, 1L, "k", raceClosed));
        listener.consume(settlementCompleted, new ConsumerRecord<>("zero.settlement.evt.v1", 0, 0L, "k", settlementCompleted));

        RaceView view = repository.findById(raceId).orElseThrow();
        assertThat(view.pool(poolId)).isNotNull();
        assertThat(view.pool(poolId).settlementUpdatedAt()).isEqualTo(Instant.parse("2025-01-15T10:10:00Z"));
        assertThat(view.totalPayoutCents()).isEqualTo(1234L);
    }

    @Test
    void consumesBetRegisteredSelectionKeyIntoPoolSelectionTotals() {
        UUID raceId = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
        UUID poolId = UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc");

        String raceOpened = """
                {
                  "eventId":"11111111-1111-1111-1111-111111111111",
                  "eventType":"race.opened.v1",
                  "eventVersion":"v1",
                  "occurredAt":"2025-01-15T09:55:00Z",
                  "source":"event-service",
                  "correlationId":"corr-1",
                  "payload":{
                    "raceId":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa",
                    "meetingId":"bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb",
                    "raceNumber":5,
                    "scheduledStart":"2025-01-15T10:00:00Z",
                    "openedAt":"2025-01-15T09:55:00Z"
                  }
                }
                """;
        String poolActivated = """
                {
                  "eventId":"11111111-1111-1111-1111-111111111113",
                  "eventType":"pool.activated.v1",
                  "eventVersion":"v1",
                  "occurredAt":"2025-01-15T09:56:00Z",
                  "source":"pool-service",
                  "correlationId":"corr-1",
                  "payload":{
                    "poolId":"cccccccc-cccc-cccc-cccc-cccccccccccc",
                    "raceId":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa",
                    "poolCode":"FORECAST",
                    "activatedAt":"2025-01-15T09:56:00Z"
                  }
                }
                """;
        String betRegistered = """
                {
                  "eventId":"22222222-2222-2222-2222-222222222223",
                  "eventType":"betting.bet.registered.v1",
                  "eventVersion":"v1",
                  "occurredAt":"2025-01-15T09:57:00Z",
                  "source":"pool-service",
                  "correlationId":"corr-2",
                  "payload":{
                    "betId":"bet-1",
                    "ticketId":"ticket-1",
                    "poolId":"cccccccc-cccc-cccc-cccc-cccccccccccc",
                    "accountId":"acct-1",
                    "stake":30.00,
                    "selectionIndex":123,
                    "selectionMask1":3,
                    "selectionMask2":0,
                    "selectionMask3":0,
                    "selectionMask4":0,
                    "poolTotal":30.00,
                    "selectionTotal":10.00,
                    "currency":"HKD",
                    "registeredAt":"2025-01-15T09:57:00Z"
                  }
                }
                """;

        listener.consume(raceOpened, new ConsumerRecord<>("zero.event.evt.v1", 0, 0L, "k", raceOpened));
        listener.consume(poolActivated, new ConsumerRecord<>("zero.pool.evt.v1", 0, 0L, "k", poolActivated));
        listener.consume(betRegistered, new ConsumerRecord<>("zero.pool.evt.v1", 0, 1L, "k", betRegistered));

        RaceView view = repository.findById(raceId).orElseThrow();
        assertThat(view.pool(poolId).selectionTotalsCents())
                .containsEntry("FORECAST:1,2", 1000L);
    }

    @Test
    void ignoresBetRegisteredWithoutCanonicalSelectionIdentity() {
        UUID raceId = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
        UUID poolId = UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc");

        String raceOpened = """
                {
                  "eventId":"11111111-1111-1111-1111-111111111111",
                  "eventType":"race.opened.v1",
                  "eventVersion":"v1",
                  "occurredAt":"2025-01-15T09:55:00Z",
                  "source":"event-service",
                  "correlationId":"corr-1",
                  "payload":{
                    "raceId":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa",
                    "meetingId":"bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb",
                    "raceNumber":5,
                    "scheduledStart":"2025-01-15T10:00:00Z",
                    "openedAt":"2025-01-15T09:55:00Z"
                  }
                }
                """;
        String poolActivated = """
                {
                  "eventId":"11111111-1111-1111-1111-111111111113",
                  "eventType":"pool.activated.v1",
                  "eventVersion":"v1",
                  "occurredAt":"2025-01-15T09:56:00Z",
                  "source":"pool-service",
                  "correlationId":"corr-1",
                  "payload":{
                    "poolId":"cccccccc-cccc-cccc-cccc-cccccccccccc",
                    "raceId":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa",
                    "poolCode":"FORECAST",
                    "activatedAt":"2025-01-15T09:56:00Z"
                  }
                }
                """;
        String betRegisteredInvalid = """
                {
                  "eventId":"22222222-2222-2222-2222-222222222224",
                  "eventType":"betting.bet.registered.v1",
                  "eventVersion":"v1",
                  "occurredAt":"2025-01-15T09:57:00Z",
                  "source":"pool-service",
                  "correlationId":"corr-2",
                  "payload":{
                    "betId":"bet-invalid-1",
                    "ticketId":"ticket-invalid-1",
                    "poolId":"cccccccc-cccc-cccc-cccc-cccccccccccc",
                    "accountId":"acct-1",
                    "stake":30.00,
                    "selectionIndex":-1,
                    "selectionMask1":0,
                    "selectionMask2":0,
                    "selectionMask3":0,
                    "selectionMask4":0,
                    "poolTotal":30.00,
                    "selectionTotal":10.00,
                    "currency":"HKD",
                    "registeredAt":"2025-01-15T09:57:00Z"
                  }
                }
                """;

        listener.consume(raceOpened, new ConsumerRecord<>("zero.event.evt.v1", 0, 0L, "k", raceOpened));
        listener.consume(poolActivated, new ConsumerRecord<>("zero.pool.evt.v1", 0, 0L, "k", poolActivated));
        listener.consume(betRegisteredInvalid, new ConsumerRecord<>("zero.pool.evt.v1", 0, 1L, "k", betRegisteredInvalid));

        RaceView view = repository.findById(raceId).orElseThrow();
        assertThat(view.pool(poolId).selectionTotalsCents()).isEmpty();
    }

    @Test
    void consumesDividendDeclaredFromSelectionDividendsWhenLegacyDividendMapIsEmpty() {
        UUID raceId = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
        UUID poolId = UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc");

        String raceOpened = """
                {
                  "eventId":"11111111-1111-1111-1111-111111111111",
                  "eventType":"race.opened.v1",
                  "eventVersion":"v1",
                  "occurredAt":"2025-01-15T09:55:00Z",
                  "source":"event-service",
                  "correlationId":"corr-1",
                  "payload":{
                    "raceId":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa",
                    "meetingId":"bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb",
                    "raceNumber":5,
                    "scheduledStart":"2025-01-15T10:00:00Z",
                    "openedAt":"2025-01-15T09:55:00Z"
                  }
                }
                """;
        String poolActivated = """
                {
                  "eventId":"11111111-1111-1111-1111-111111111113",
                  "eventType":"pool.activated.v1",
                  "eventVersion":"v1",
                  "occurredAt":"2025-01-15T09:56:00Z",
                  "source":"pool-service",
                  "correlationId":"corr-1",
                  "payload":{
                    "poolId":"cccccccc-cccc-cccc-cccc-cccccccccccc",
                    "raceId":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa",
                    "poolCode":"TIERCE",
                    "activatedAt":"2025-01-15T09:56:00Z"
                  }
                }
                """;
        String dividendDeclared = """
                {
                  "eventId":"66666666-6666-6666-6666-666666666666",
                  "eventType":"betting.dividend.declared.v1",
                  "eventVersion":"v1",
                  "occurredAt":"2025-01-15T10:20:00Z",
                  "source":"settlement-service",
                  "correlationId":"corr-6",
                  "payload":{
                    "poolId":"cccccccc-cccc-cccc-cccc-cccccccccccc",
                    "raceId":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa",
                    "declaredAt":"2025-01-15T10:20:00Z",
                    "dividends":{},
                    "selectionDividends":[
                      {"selectionKey":"TIERCE:1-2-3","selectionMask1":1,"selectionMask2":2,"selectionMask3":4,"selectionMask4":0,"dividend":15.50}
                    ],
                    "ruleVersion":"rules-v1",
                    "roundingMode":"WHOLE_DOLLAR_DOWN",
                    "currency":"HKD",
                    "carryForwardAmount":0,
                    "carryForward":false,
                    "resultVersion":1,
                    "dividendVersion":1,
                    "previousDividendVersion":0
                  }
                }
                """;

        listener.consume(raceOpened, new ConsumerRecord<>("zero.event.evt.v1", 0, 0L, "k", raceOpened));
        listener.consume(poolActivated, new ConsumerRecord<>("zero.pool.evt.v1", 0, 0L, "k", poolActivated));
        listener.consume(dividendDeclared, new ConsumerRecord<>("zero.settlement.evt.v1", 0, 0L, "k", dividendDeclared));

        RaceView view = repository.findById(raceId).orElseThrow();
        assertThat(view.pool(poolId).declaredDividendCents()).isEqualTo(1550L);
    }

    @Test
    void consumesRaceResultCorrectedAndIgnoresOutOfOrderOlderResult() {
        UUID raceId = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");

        String raceOpened = """
                {
                  "eventId":"11111111-1111-1111-1111-111111111111",
                  "eventType":"race.opened.v1",
                  "eventVersion":"v1",
                  "occurredAt":"2025-01-15T09:55:00Z",
                  "source":"event-service",
                  "correlationId":"corr-1",
                  "payload":{
                    "raceId":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa",
                    "meetingId":"bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb",
                    "raceNumber":5,
                    "poolIds":["cccccccc-cccc-cccc-cccc-cccccccccccc"],
                    "scheduledStart":"2025-01-15T10:00:00Z",
                    "openedAt":"2025-01-15T09:55:00Z"
                  }
                }
                """;
        String raceResultPublished = """
                {
                  "eventId":"33333333-3333-3333-3333-333333333333",
                  "eventType":"race.result.published.v1",
                  "eventVersion":"v1",
                  "occurredAt":"2025-01-15T10:15:00Z",
                  "source":"event-service",
                  "correlationId":"corr-3",
                  "payload":{
                    "raceId":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa",
                    "placings":[
                      {"position":1,"runnerNumber":"1","deadHeat":false},
                      {"position":2,"runnerNumber":"2","deadHeat":false}
                    ],
                    "publishedAt":"2025-01-15T10:15:00Z"
                  }
                }
                """;
        String raceClosed = """
                {
                  "eventId":"22222222-2222-2222-2222-222222222223",
                  "eventType":"race.closed.v1",
                  "eventVersion":"v1",
                  "occurredAt":"2025-01-15T10:10:00Z",
                  "source":"event-service",
                  "correlationId":"corr-2",
                  "payload":{
                    "raceId":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa",
                    "poolIds":["cccccccc-cccc-cccc-cccc-cccccccccccc"],
                    "closedAt":"2025-01-15T10:10:00Z",
                    "closureReason":"RACE_CLOSED"
                  }
                }
                """;
        String raceResultCorrected = """
                {
                  "eventId":"44444444-4444-4444-4444-444444444444",
                  "eventType":"race.result.corrected.v1",
                  "eventVersion":"v1",
                  "occurredAt":"2025-01-15T10:20:00Z",
                  "source":"event-service",
                  "correlationId":"corr-4",
                  "payload":{
                    "raceId":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa",
                    "previousResultVersion":1,
                    "correctedResultVersion":2,
                    "placings":[
                      {"position":1,"runnerNumber":"3","deadHeat":false},
                      {"position":2,"runnerNumber":"2","deadHeat":false}
                    ],
                    "correctedAt":"2025-01-15T10:20:00Z"
                  }
                }
                """;
        String olderRaceResult = """
                {
                  "eventId":"55555555-5555-5555-5555-555555555555",
                  "eventType":"race.result.published.v1",
                  "eventVersion":"v1",
                  "occurredAt":"2025-01-15T10:16:00Z",
                  "source":"event-service",
                  "correlationId":"corr-5",
                  "payload":{
                    "raceId":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa",
                    "placings":[
                      {"position":1,"runnerNumber":"9","deadHeat":false},
                      {"position":2,"runnerNumber":"8","deadHeat":false}
                    ],
                    "publishedAt":"2025-01-15T10:16:00Z"
                  }
                }
                """;

        listener.consume(raceOpened, new ConsumerRecord<>("zero.event.evt.v1", 0, 0L, "k", raceOpened));
        listener.consume(raceClosed, new ConsumerRecord<>("zero.event.evt.v1", 0, 1L, "k", raceClosed));
        listener.consume(raceResultPublished, new ConsumerRecord<>("zero.event.evt.v1", 0, 2L, "k", raceResultPublished));
        listener.consume(raceResultCorrected, new ConsumerRecord<>("zero.event.evt.v1", 0, 3L, "k", raceResultCorrected));
        listener.consume(olderRaceResult, new ConsumerRecord<>("zero.event.evt.v1", 0, 4L, "k", olderRaceResult));

        RaceView view = repository.findById(raceId).orElseThrow();
        assertThat(view.officialOutcome()).contains("3-2");
        assertThat(view.resultPublishedAt()).contains(Instant.parse("2025-01-15T10:20:00Z"));
    }

    private static final class InMemoryRaceViewRepository implements RaceViewRepository {

        private final Map<UUID, RaceView> store = new HashMap<>();

        @Override
        public RaceView save(RaceView raceView) {
            store.put(raceView.raceId(), raceView);
            return raceView;
        }

        @Override
        public Optional<RaceView> findById(UUID raceId) {
            return Optional.ofNullable(store.get(raceId));
        }

        @Override
        public Optional<RaceView> findByPoolId(UUID poolId) {
            return store.values().stream()
                    .filter(view -> view.pool(poolId) != null)
                    .findFirst();
        }

        @Override
        public List<RaceView> findByMeeting(UUID meetingId) {
            return new ArrayList<>();
        }

        @Override
        public List<RaceView> findUpcoming(OffsetDateTime from, OffsetDateTime to) {
            return new ArrayList<>();
        }

        @Override
        public List<RaceView> findByPhase(RacePhase phase) {
            return new ArrayList<>();
        }
    }
}
