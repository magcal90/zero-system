package com.zero.wagering.application.grpc;

import com.google.protobuf.Timestamp;
import com.google.type.Money;
import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.grpc.common.v1.Attribute;
import com.zero.grpc.common.v1.BetId;
import com.zero.grpc.common.v1.Channel;
import com.zero.grpc.selection.v1.BetSelectionMask;
import com.zero.grpc.selection.v1.PoolType;
import com.zero.grpc.selection.v1.SelectionFormat;
import com.zero.grpc.wagering.v1.GetTicketRequest;
import com.zero.grpc.wagering.v1.GetTicketResponse;
import com.zero.grpc.wagering.v1.PlaceInternalBetRequest;
import com.zero.grpc.wagering.v1.PlaceInternalBetResponse;
import com.zero.wagering.application.WageringApplication;
import com.zero.wagering.application.support.TestKafkaConfig;
import com.zero.wagering.application.support.TestKafkaConfig.RecordingKafkaEventPublisher;
import com.zero.wagering.domain.application.service.TicketRepository;
import com.zero.wagering.domain.application.service.WageringTicket;
import com.zero.wagering.domain.application.service.WageringEventGateway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Base64;
import java.util.List;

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

    @BeforeEach
    void clearEvents() {
        recordingKafkaEventPublisher.clear();
    }

    @Test
    void placeInternalBetAcceptsBetAndStoresTicket() {
        PlaceInternalBetRequest request = sampleRequest();

        TestStreamObserver<PlaceInternalBetResponse> observer = new TestStreamObserver<>();

        grpcService.placeInternalBet(request, observer);

        PlaceInternalBetResponse response = observer.await();
        assertThat(response.getAccepted()).isTrue();

        WageringTicket ticket = ticketRepository.findByTicketId("ticket-grpc-1").orElseThrow();
        assertThat(ticket.acceptedBets()).hasSize(1);
        assertThat(ticket.acceptedBets().get(0).totalStake()).isEqualByComparingTo(new BigDecimal("12.5"));

        assertThat(recordingKafkaEventPublisher.topics()).contains(KafkaTopics.BET_EVENTS);
        assertThat(recordingKafkaEventPublisher.envelopes()).extracting(EventEnvelope::eventType)
                .contains("betting.bet.placed.v1");
    }

    @Test
    void getTicketReturnsStoredDocument() {
        TestStreamObserver<PlaceInternalBetResponse> placeObserver = new TestStreamObserver<>();
        grpcService.placeInternalBet(sampleRequest(), placeObserver);
        placeObserver.await();

        TestStreamObserver<GetTicketResponse> responseObserver = new TestStreamObserver<>();

        grpcService.getTicket(GetTicketRequest.newBuilder().setTicketId("ticket-grpc-1").build(), responseObserver);

        GetTicketResponse response = responseObserver.await();
        assertThat(response.getTicketDocument().isEmpty()).isFalse();

        String json = response.getTicketDocument().toStringUtf8();
        assertThat(json).contains("ticket-grpc-1");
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
