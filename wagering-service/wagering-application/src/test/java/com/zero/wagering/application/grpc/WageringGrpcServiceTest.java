package com.zero.wagering.application.grpc;

import com.google.protobuf.Timestamp;
import com.google.type.Money;
import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.v1.Attribute;
import com.zero.common.v1.BetId;
import com.zero.common.v1.Channel;
import com.zero.selection.v1.BetSelectionMask;
import com.zero.selection.v1.PoolType;
import com.zero.selection.v1.SelectionFormat;
import com.zero.wagering.v1.GetTicketRequest;
import com.zero.wagering.v1.GetTicketResponse;
import com.zero.wagering.v1.PlaceInternalBetRequest;
import com.zero.wagering.v1.PlaceInternalBetResponse;
import com.zero.wagering.application.WageringApplication;
import com.zero.wagering.application.support.TestKafkaConfig;
import com.zero.wagering.application.support.TestKafkaConfig.RecordingKafkaEventPublisher;
import com.zero.wagering.domain.application.service.TicketRepository;
import com.zero.wagering.domain.application.service.WageringTicket;
import com.zero.wagering.domain.application.service.BetPlacementSaga;
import com.zero.wagering.domain.application.service.BetPlacementSagaRepository;
import com.zero.wagering.domain.core.BetDescriptor;
import com.zero.wagering.domain.application.service.TicketStatus;
import com.zero.common.domain.BetSelection;
import com.zero.common.domain.bets.Bet;
import com.zero.common.domain.bets.BetStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(classes = WageringApplication.class)
@ActiveProfiles("test")
@Import(TestKafkaConfig.class)
@Transactional
class WageringGrpcServiceTest {

    @Autowired
    private WageringGrpcService grpcService;

    @Autowired
    private TicketRepository ticketRepository;

    @Autowired
    private RecordingKafkaEventPublisher recordingKafkaEventPublisher;

    @Autowired
    private BetPlacementSagaRepository sagaRepository;

    @BeforeEach
    void clearEvents() {
        recordingKafkaEventPublisher.clear();
    }

    @Test
    void placeInternalBetReturnsPendingAndEmitsEvents() {
        PlaceInternalBetRequest request = sampleRequest();

        TestStreamObserver<PlaceInternalBetResponse> observer = new TestStreamObserver<>();

        grpcService.placeInternalBet(request, observer);

        PlaceInternalBetResponse response = observer.await();
        assertThat(response.getAccepted()).isFalse();
        assertThat(response.getStatusReason()).isEqualTo("PENDING");

        assertThat(ticketRepository.findByTicketId("ticket-grpc-1")).isEmpty();

        assertThat(recordingKafkaEventPublisher.topics())
                .contains(KafkaTopics.WAGERING_EVENTS, KafkaTopics.WALLET_COMMANDS);
        assertThat(recordingKafkaEventPublisher.envelopes())
                .extracting(envelope -> envelope.eventType())
                .contains("betting.bet.requested.v1", "account.wallet.debit-requested.v1");
    }

    @Test
    void getTicketReturnsStoredDocument() {
        saveSampleTicket();

        TestStreamObserver<GetTicketResponse> responseObserver = new TestStreamObserver<>();

        grpcService.getTicket(GetTicketRequest.newBuilder().setTicketId("ticket-grpc-1").build(), responseObserver);

        GetTicketResponse response = responseObserver.await();
        assertThat(response.getTicketDocument().isEmpty()).isFalse();

        String json = response.getTicketDocument().toStringUtf8();
        assertThat(json).contains("ticket-grpc-1");
    }

    @Test
    void computesCombinationCountForBoxSelection() {
        PlaceInternalBetRequest request = PlaceInternalBetRequest.newBuilder()
                .setBet(BetId.newBuilder()
                        .setTicketId("ticket-box-1")
                        .setBetId("bet-box-1")
                        .build())
                .setBetType(PoolType.POOL_TRIO)
                .setSelection(BetSelectionMask.newBuilder()
                        .setPoolType(PoolType.POOL_TRIO)
                        .setSelectionFormat(SelectionFormat.SELECTION_BOX)
                        .addPlaceMasks(maskOf(1, 2, 3, 4))
                        .build())
                .setStake(Money.newBuilder()
                        .setCurrencyCode("HKD")
                        .setUnits(8)
                        .build())
                .setChannel(Channel.ONLINE_APP)
                .setCorrelationId("corr-box-1")
                .addAttributes(Attribute.newBuilder().setKey("accountId").setValue("acct-box-1").build())
                .addAttributes(Attribute.newBuilder().setKey("requestId").setValue("req-box-1").build())
                .addAttributes(Attribute.newBuilder().setKey("poolId").setValue("TRIO").build())
                .build();

        TestStreamObserver<PlaceInternalBetResponse> observer = new TestStreamObserver<>();
        grpcService.placeInternalBet(request, observer);
        observer.await();

        BetPlacementSaga saga = sagaRepository.findByRequestId("req-box-1").orElseThrow();
        assertThat(saga.betDescriptors()).hasSize(1);
        BetDescriptor descriptor = saga.betDescriptors().get(0);
        assertThat(descriptor.combinationsCount()).isEqualTo(4);
        assertThat(descriptor.baseStake()).isEqualByComparingTo("2.000000");
        assertThat(descriptor.betUnit()).isEqualByComparingTo("1.000000");
        assertThat(descriptor.selection().lineCount()).isEqualTo(4);
    }

    private PlaceInternalBetRequest sampleRequest() {
        Instant now = Instant.now();
        return PlaceInternalBetRequest.newBuilder()
                .setBet(BetId.newBuilder()
                        .setTicketId("ticket-grpc-1")
                        .setBetId("bet-grpc-1")
                        .build())
                .setBetType(PoolType.POOL_WIN)
                .setSelection(BetSelectionMask.newBuilder()
                        .setPoolType(PoolType.POOL_WIN)
                        .setSelectionFormat(SelectionFormat.SELECTION_SIMPLE)
                        .addPlaceMasks(1L)
                        .addMetadataKeys("runner")
                        .addMetadataValues("3")
                        .build())
                .setStake(Money.newBuilder()
                        .setCurrencyCode("HKD")
                        .setUnits(12)
                        .setNanos(500_000_000)
                        .build())
                .setChannel(Channel.ONLINE_APP)
                .setCreatedAt(Timestamp.newBuilder().setSeconds(now.getEpochSecond()).build())
                .setCorrelationId("corr-grpc-1")
                .addAttributes(Attribute.newBuilder().setKey("accountId").setValue("acct-grpc-1").build())
                .addAttributes(Attribute.newBuilder().setKey("requestId").setValue("req-grpc-1").build())
                .addAttributes(Attribute.newBuilder().setKey("poolId").setValue("WIN").build())
                .build();
    }

    private long maskOf(int... horses) {
        long mask = 0L;
        for (int horse : horses) {
            if (horse < 1) {
                continue;
            }
            mask |= 1L << (horse - 1);
        }
        return mask;
    }

    private void saveSampleTicket() {
        Instant now = Instant.parse("2025-01-01T00:00:00Z");
        BetSelection selection = new BetSelection(
                com.zero.common.domain.bets.BetPoolType.WIN,
                com.zero.common.domain.bets.SelectionFormat.SIMPLE,
                List.of(0x1L),
                null,
                Map.of()
        );
        Bet bet = new Bet(
                "bet-grpc-1",
                "acct-grpc-1",
                "pool-1",
                List.of(selection),
                BigDecimal.ONE,
                BigDecimal.valueOf(12.5),
                1,
                BigDecimal.valueOf(12.5),
                BetStatus.ACCEPTED,
                now
        );
        WageringTicket ticket = new WageringTicket(
                "ticket-grpc-1",
                "req-grpc-1",
                "corr-grpc-1",
                "acct-grpc-1",
                "ONLINE_APP",
                "HKD",
                now,
                TicketStatus.ACCEPTED,
                1,
                0,
                List.of(bet)
        );
        ticketRepository.save(ticket);
    }

    private static final class TestStreamObserver<T> implements io.grpc.stub.StreamObserver<T> {

        private T value;
        private Throwable error;
        private boolean completed;

        @Override
        public void onNext(T value) {
            this.value = value;
        }

        @Override
        public void onError(Throwable t) {
            this.error = t;
        }

        @Override
        public void onCompleted() {
            this.completed = true;
        }

        T await() {
            if (error != null) {
                if (error instanceof RuntimeException runtime) {
                    throw runtime;
                }
                throw new RuntimeException(error);
            }
            if (!completed) {
                throw new IllegalStateException("Stream not completed");
            }
            return value;
        }
    }
}
