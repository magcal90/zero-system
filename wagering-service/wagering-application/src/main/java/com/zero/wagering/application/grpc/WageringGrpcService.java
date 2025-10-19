package com.zero.wagering.application.grpc;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.protobuf.ByteString;
import com.google.protobuf.Timestamp;
import com.zero.common.domain.BetSelection;
import com.zero.common.domain.BetTypeRegistry;
import com.zero.common.domain.BetTypeRules;
import com.zero.common.domain.bets.BetPoolType;
import com.zero.common.domain.bets.BetCombinationGenerator;
import com.zero.common.domain.bets.CombinationUtils;
import com.zero.common.domain.bets.ExpansionMode;
import com.zero.common.v1.Attribute;
import com.zero.common.v1.Channel;
import com.zero.selection.v1.BetSelectionMask;
import com.zero.selection.v1.PoolType;
import com.zero.wagering.v1.GetTicketRequest;
import com.zero.wagering.v1.GetTicketResponse;
import com.zero.wagering.v1.PlaceInternalBetRequest;
import com.zero.wagering.v1.PlaceInternalBetResponse;
import com.zero.wagering.v1.WageringServiceGrpc;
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
import java.util.*;
import java.util.stream.Collectors;

@GrpcService
public class WageringGrpcService extends WageringServiceGrpc.WageringServiceImplBase {

    private static final String DEFAULT_ACCOUNT_ID = "anonymous-account";
    private static final Map<BetPoolType, Integer> POOL_REQUIRED_SELECTIONS = Map.of(
            BetPoolType.WIN, 1,
            BetPoolType.PLACE, 1,
            BetPoolType.FORECAST, 2,
            BetPoolType.PLACE_FORECAST, 2,
            BetPoolType.TIERCE, 3,
            BetPoolType.TRIO, 3,
            BetPoolType.QUARTET, 4,
            BetPoolType.QUADRO, 4,
            BetPoolType.TRIPLE_TRIO, 3,
            BetPoolType.ROLL_WIN, 1
    );
    private static final Set<BetPoolType> ORDERED_POOLS = EnumSet.of(BetPoolType.TIERCE, BetPoolType.QUARTET);

    private final PlaceBetApplicationService placeBetApplicationService;
    private final TicketRepository ticketRepository;
    private final ObjectMapper objectMapper;
    private final BetTypeRegistry betTypeRegistry;

    public WageringGrpcService(PlaceBetApplicationService placeBetApplicationService,
                               TicketRepository ticketRepository,
                               ObjectMapper objectMapper,
                               BetTypeRegistry betTypeRegistry) {
        this.placeBetApplicationService = placeBetApplicationService;
        this.ticketRepository = ticketRepository;
        this.objectMapper = objectMapper;
        this.betTypeRegistry = betTypeRegistry;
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

        BetSelectionMask selectionMask = request.getSelection();
        Map<String, String> selectionMetadata = toMetadata(selectionMask.getMetadataKeysList(), selectionMask.getMetadataValuesList());
        PoolType protoPoolType = selectionMask.getPoolType() == PoolType.POOL_TYPE_UNSPECIFIED
                ? request.getBetType()
                : selectionMask.getPoolType();
        BetPoolType poolType = toPoolType(protoPoolType);
        com.zero.common.domain.bets.SelectionFormat selectionFormat = toSelectionFormat(selectionMask.getSelectionFormat());

        int combinations = computeCombinations(selectionMask, poolType, selectionFormat);
        if (combinations < 1) {
            combinations = 1;
        }

        BigDecimal totalStake = toBigDecimal(request.getStake());
        BigDecimal baseStake = resolveBaseStake(poolType, combinations, totalStake);
        BigDecimal betUnit = resolveBetUnit(totalStake, baseStake, combinations);
        String currency = request.getStake().getCurrencyCode();

        Integer lineCount = selectionMask.getLineCount() == 0 ? combinations : selectionMask.getLineCount();
        String poolId = nullSafe(attributes.get("poolId"));
        if (poolId == null) {
            poolId = nullSafe(attributes.get("pool_id"));
        }
        if (poolId == null) {
            poolId = request.getBetType().name();
        }

        BetSelectionCommand selection = new BetSelectionCommand(
                poolType,
                selectionFormat,
                selectionMask.getPlaceMasksList(),
                lineCount,
                selectionMetadata
        );

        BetEntryCommand entry = new BetEntryCommand(
                betId,
                poolId,
                betUnit,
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

    private int computeCombinations(BetSelectionMask selectionMask,
                                    BetPoolType poolType,
                                    com.zero.common.domain.bets.SelectionFormat selectionFormat) {
        if (selectionMask.getLineCount() > 0) {
            return selectionMask.getLineCount();
        }
        int required = POOL_REQUIRED_SELECTIONS.getOrDefault(poolType, 1);
        if (required <= 1) {
            return 1;
        }
        List<List<Integer>> positional = selectionMask.getPlaceMasksList().stream()
                .map(this::decodeMask)
                .filter(list -> !list.isEmpty())
                .collect(Collectors.toList());
        if (positional.isEmpty()) {
            return 1;
        }

        boolean orderMatters = ORDERED_POOLS.contains(poolType);
        switch (selectionFormat) {
            case BOX, SYSTEM -> {
                List<Integer> numbers = positional.stream()
                        .flatMap(List::stream)
                        .distinct()
                        .sorted()
                        .toList();
                if (numbers.size() < required) {
                    return 1;
                }
                return toInt(orderMatters
                        ? CombinationUtils.nPk(numbers.size(), required)
                        : CombinationUtils.nCk(numbers.size(), required));
            }
            case SIMPLE -> {
                return 1;
            }
            default -> {
                List<List<Integer>> limited = positional.size() > required
                        ? positional.subList(0, required)
                        : positional;
                return BetCombinationGenerator
                        .expandFromPositions(limited, orderMatters)
                        .size();
            }
        }
    }

    private List<Integer> decodeMask(long mask) {
        if (mask == 0L) {
            return List.of();
        }
        List<Integer> horses = new ArrayList<>();
        long remaining = mask;
        int bit = 0;
        while (remaining != 0L) {
            if ((remaining & 1L) == 1L) {
                horses.add(bit + 1);
            }
            remaining >>>= 1;
            bit++;
        }
        return horses;
    }

    private BigDecimal resolveBaseStake(BetPoolType poolType, int combinations, BigDecimal totalStake) {
        BigDecimal unitPrice = betTypeRegistry.findRulesByCode(resolveRuleCode(poolType))
                .flatMap(BetTypeRules::unitPrice)
                .orElse(null);
        if (unitPrice != null && unitPrice.signum() > 0) {
            return unitPrice.setScale(6, RoundingMode.HALF_UP);
        }
        if (combinations > 0) {
            return totalStake.divide(BigDecimal.valueOf(combinations), 6, RoundingMode.HALF_UP);
        }
        return totalStake;
    }

    private BigDecimal resolveBetUnit(BigDecimal totalStake, BigDecimal baseStake, int combinations) {
        if (baseStake == null || baseStake.signum() <= 0 || combinations <= 0) {
            return BigDecimal.ONE;
        }
        BigDecimal divisor = baseStake.multiply(BigDecimal.valueOf(combinations));
        if (divisor.signum() == 0) {
            return BigDecimal.ONE;
        }
        BigDecimal fraction = totalStake.divide(divisor, 6, RoundingMode.HALF_UP);
        if (fraction.signum() <= 0) {
            return BigDecimal.ONE;
        }
        return fraction;
    }

    private String resolveRuleCode(BetPoolType poolType) {
        if (poolType == BetPoolType.ROLL_WIN) {
            return "ROLL";
        }
        return poolType.name();
    }

    private int toInt(java.math.BigInteger value) {
        if (value.compareTo(java.math.BigInteger.valueOf(Integer.MAX_VALUE)) > 0) {
            return Integer.MAX_VALUE;
        }
        return value.intValue();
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

    private com.zero.common.domain.bets.SelectionFormat toSelectionFormat(com.zero.selection.v1.SelectionFormat format) {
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
