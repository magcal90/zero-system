package com.zero.wagering.application.grpc;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.protobuf.ByteString;
import com.google.protobuf.Timestamp;
import com.zero.common.domain.BetSelection;
import com.zero.common.domain.bets.BetPoolType;
import com.zero.grpc.common.v1.Attribute;
import com.zero.grpc.common.v1.Channel;
import com.zero.grpc.selection.v1.BetSelectionMask;
import com.zero.grpc.selection.v1.PoolType;
import com.zero.grpc.wagering.v1.GetTicketRequest;
import com.zero.grpc.wagering.v1.GetTicketResponse;
import com.zero.grpc.wagering.v1.PlaceInternalBetRequest;
import com.zero.grpc.wagering.v1.PlaceInternalBetResponse;
import com.zero.grpc.wagering.v1.WageringServiceGrpc;
import com.zero.wagering.application.web.PlaceBetDtoMapper;
import com.zero.wagering.domain.application.service.BetEntryCommand;
import com.zero.wagering.domain.application.service.BetSelectionCommand;
import com.zero.wagering.domain.application.service.PlaceBetApplicationService;
import com.zero.wagering.domain.application.service.PlaceBetCommand;
import com.zero.wagering.domain.application.service.PlaceBetResult;
import com.zero.wagering.domain.application.service.TicketRepository;
import com.zero.wagering.domain.application.service.WageringTicket;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import org.springframework.grpc.server.service.GrpcService;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@GrpcService
public class WageringGrpcService extends WageringServiceGrpc.WageringServiceImplBase {

    private static final String DEFAULT_ACCOUNT_ID = "anonymous-account";

    private final PlaceBetApplicationService placeBetApplicationService;
    private final TicketRepository ticketRepository;
    private final ObjectMapper objectMapper;

    public WageringGrpcService(PlaceBetApplicationService placeBetApplicationService,
                               TicketRepository ticketRepository,
                               ObjectMapper objectMapper) {
        this.placeBetApplicationService = placeBetApplicationService;
        this.ticketRepository = ticketRepository;
        this.objectMapper = objectMapper;
    }

    @Override
    public void placeInternalBet(PlaceInternalBetRequest request,
                                 StreamObserver<PlaceInternalBetResponse> responseObserver) {
        try {
            PlaceBetCommand command = mapCommand(request);
            PlaceBetResult result = placeBetApplicationService.placeBet(command);

            boolean accepted = switch (result.status()) {
                case ACCEPTED, PARTIALLY_ACCEPTED -> true;
                default -> false;
            };
            PlaceInternalBetResponse response = PlaceInternalBetResponse.newBuilder()
                    .setAccepted(accepted)
                    .setStatusReason(result.status().name())
                    .build();

            responseObserver.onNext(response);
            responseObserver.onCompleted();
        } catch (RuntimeException ex) {
            responseObserver.onError(Status.INTERNAL
                    .withDescription(ex.getMessage())
                    .withCause(ex)
                    .asRuntimeException());
        }
    }

    @Override
    public void getTicket(GetTicketRequest request,
                          StreamObserver<GetTicketResponse> responseObserver) {
        try {
            Optional<WageringTicket> ticket = ticketRepository.findByTicketId(request.getTicketId());
            if (ticket.isEmpty()) {
                responseObserver.onError(Status.NOT_FOUND
                        .withDescription("Ticket not found")
                        .asRuntimeException());
                return;
            }

            byte[] document = objectMapper.writeValueAsBytes(PlaceBetDtoMapper.fromTicket(ticket.get()));
            GetTicketResponse response = GetTicketResponse.newBuilder()
                    .setTicketDocument(ByteString.copyFrom(document))
                    .build();
            responseObserver.onNext(response);
            responseObserver.onCompleted();
        } catch (JsonProcessingException ex) {
            responseObserver.onError(Status.INTERNAL
                    .withDescription("Failed to serialize ticket")
                    .withCause(ex)
                    .asRuntimeException());
        }
    }

    private PlaceBetCommand mapCommand(PlaceInternalBetRequest request) {
        Map<String, String> attributes = toAttributes(request.getAttributesList());
        String ticketId = nullSafe(request.getBet().getTicketId());
        String betId = nullSafe(request.getBet().getBetId());
        String requestId = nullSafe(attributes.get("requestId"));
        String correlationId = nullSafe(request.getCorrelationId());
        String accountId = nullSafe(attributes.get("accountId"));
        if (accountId == null) {
            accountId = nullSafe(attributes.get("account_id"));
        }
        if (accountId == null) {
            accountId = DEFAULT_ACCOUNT_ID;
        }
        String channel = mapChannel(request.getChannel());

        BigDecimal totalStake = toBigDecimal(request.getStake());
        BigDecimal baseStake = totalStake;
        BigDecimal stakeFraction = BigDecimal.ONE;
        int combinations = 1;
        String currency = request.getStake().getCurrencyCode();

        BetSelectionMask selectionMask = request.getSelection();
        Map<String, String> selectionMetadata = toMetadata(selectionMask.getMetadataKeysList(), selectionMask.getMetadataValuesList());
        Integer lineCount = selectionMask.getLineCount() == 0 ? null : selectionMask.getLineCount();
        String poolId = nullSafe(attributes.get("poolId"));
        if (poolId == null) {
            poolId = nullSafe(attributes.get("pool_id"));
        }
        if (poolId == null) {
            poolId = request.getBetType().name();
        }

        BetSelectionCommand selection = new BetSelectionCommand(
                toPoolType(request.getBetType()),
                toSelectionFormat(selectionMask.getSelectionFormat()),
                selectionMask.getPlaceMasksList(),
                lineCount,
                selectionMetadata
        );

        BetEntryCommand entry = new BetEntryCommand(
                betId,
                poolId,
                stakeFraction,
                baseStake,
                combinations,
                totalStake,
                selection
        );

        return new PlaceBetCommand(
                ticketId,
                requestId,
                correlationId,
                accountId,
                channel,
                currency,
                List.of(entry)
        );
    }

    private Map<String, String> toAttributes(List<Attribute> attributesList) {
        Map<String, String> attributes = new HashMap<>();
        for (Attribute attribute : attributesList) {
            attributes.put(attribute.getKey(), attribute.getValue());
        }
        return attributes;
    }

    private Map<String, String> toMetadata(List<String> keys, List<String> values) {
        Map<String, String> metadata = new HashMap<>();
        for (int i = 0; i < keys.size() && i < values.size(); i++) {
            metadata.put(keys.get(i), values.get(i));
        }
        return metadata;
    }

    private BetPoolType toPoolType(PoolType poolType) {
        return switch (poolType) {
            case POOL_PLACE -> BetPoolType.PLACE;
            case POOL_FORECAST -> BetPoolType.FORECAST;
            case POOL_PLACE_FORECAST -> BetPoolType.PLACE_FORECAST;
            case POOL_TIERCE -> BetPoolType.TIERCE;
            case POOL_TRIO -> BetPoolType.TRIO;
            case POOL_QUADRO -> BetPoolType.QUADRO;
            case POOL_QUARTET -> BetPoolType.QUARTET;
            case POOL_TRIPLE_TRIO -> BetPoolType.TRIPLE_TRIO;
            case POOL_ROLL_WIN -> BetPoolType.ROLL_WIN;
            case POOL_WIN, POOL_TYPE_UNSPECIFIED, UNRECOGNIZED -> BetPoolType.WIN;
        };
    }

    private com.zero.common.domain.bets.SelectionFormat toSelectionFormat(com.zero.grpc.selection.v1.SelectionFormat format) {
        return switch (format) {
            case SELECTION_BOX -> com.zero.common.domain.bets.SelectionFormat.BOX;
            case SELECTION_BANKER -> com.zero.common.domain.bets.SelectionFormat.BANKER;
            case SELECTION_DOUBLE_BANKER -> com.zero.common.domain.bets.SelectionFormat.DOUBLE_BANKER;
            case SELECTION_SYSTEM -> com.zero.common.domain.bets.SelectionFormat.SYSTEM;
            case SELECTION_SIMPLE, SELECTION_FORMAT_UNSPECIFIED, UNRECOGNIZED -> com.zero.common.domain.bets.SelectionFormat.SIMPLE;
        };
    }

    private String mapChannel(Channel channel) {
        if (channel == Channel.CHANNEL_UNSPECIFIED || channel == Channel.UNRECOGNIZED) {
            return "UNKNOWN";
        }
        return channel.name();
    }

    private BigDecimal toBigDecimal(com.google.type.Money money) {
        BigDecimal units = BigDecimal.valueOf(money.getUnits());
        BigDecimal nanos = BigDecimal.valueOf(money.getNanos(), 9);
        return units.add(nanos).setScale(9, RoundingMode.HALF_UP);
    }

    private String nullSafe(String value) {
        return value == null || value.isBlank() ? null : value;
    }
}
