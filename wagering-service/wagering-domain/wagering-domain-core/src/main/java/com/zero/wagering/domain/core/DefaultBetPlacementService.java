package com.zero.wagering.domain.core;

import com.zero.common.domain.BetSelection;
import com.zero.common.domain.BetTypeRules;
import com.zero.common.domain.BetTypeRegistry;
import com.zero.common.domain.LegSpec;
import com.zero.common.domain.bets.BetPoolType;
import com.zero.common.domain.bets.Bet;
import com.zero.common.domain.bets.BetSelectionBitmapCodec;
import com.zero.common.domain.bets.BetStatus;
import com.zero.common.domain.bets.BetTypeDefinition;
import com.zero.common.domain.YamlBetTypeRegistry;
import com.zero.common.domain.bets.SelectionFormat;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Basic domain service that accepts all incoming bets after minimal validation.
 */
public class DefaultBetPlacementService implements BetPlacementService {

    private static final Map<BetPoolType, String> RULE_CODE_LOOKUP = createRuleCodeLookup();
    private static final Map<BetPoolType, String> BET_TYPE_CODE_LOOKUP = createBetTypeCodeLookup();
    private static final Map<SelectionFormat, String> SELECTION_METHOD_CODES = createSelectionMethodCodes();

    private final BetTypeRegistry betTypeRegistry;
    private final Clock clock;
    private final Supplier<String> betIdGenerator;

    public DefaultBetPlacementService() {
        this(createDefaultRegistry(), Clock.systemUTC(), () -> UUID.randomUUID().toString());
    }

    public DefaultBetPlacementService(Clock clock) {
        this(createDefaultRegistry(), clock, () -> UUID.randomUUID().toString());
    }

    public DefaultBetPlacementService(Clock clock, Supplier<String> betIdGenerator) {
        this(createDefaultRegistry(), clock, betIdGenerator);
    }

    public DefaultBetPlacementService(BetTypeRegistry betTypeRegistry) {
        this(betTypeRegistry, Clock.systemUTC(), () -> UUID.randomUUID().toString());
    }

    public DefaultBetPlacementService(BetTypeRegistry betTypeRegistry, Clock clock) {
        this(betTypeRegistry, clock, () -> UUID.randomUUID().toString());
    }

    public DefaultBetPlacementService(BetTypeRegistry betTypeRegistry,
                                      Clock clock,
                                      Supplier<String> betIdGenerator) {
        this.betTypeRegistry = Objects.requireNonNull(betTypeRegistry, "betTypeRegistry");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.betIdGenerator = Objects.requireNonNull(betIdGenerator, "betIdGenerator");
    }

    @Override
    public BetPlacementResult placeTicket(BetPlacementRequest request) {
        List<Bet> accepted = new ArrayList<>();
        Instant now = clock.instant();

        for (BetDescriptor descriptor : request.bets()) {
            if (!isValid(descriptor)) {
                continue;
            }

            BetSelection selection = toSelection(descriptor.selection());
            String betId = descriptor.betId() != null ? descriptor.betId() : betIdGenerator.get();

            Bet bet = new Bet(
                    betId,
                    request.accountId(),
                    descriptor.poolId(),
                    List.of(selection),
                    descriptor.betUnit(),
                    descriptor.baseStake(),
                    descriptor.combinationsCount(),
                    descriptor.totalStake(),
                    BetStatus.ACCEPTED,
                    now
            );
            accepted.add(bet);
        }

        return new BetPlacementResult(accepted);
    }

    private BetSelection toSelection(BetSelectionDescriptor descriptor) {
        return new BetSelection(
                descriptor.poolType(),
                descriptor.selectionFormat(),
                descriptor.placeMasks(),
                descriptor.lineCount(),
                descriptor.metadata()
        );
    }

    private boolean isValid(BetDescriptor descriptor) {
        BetSelectionDescriptor selection = descriptor.selection();
        String ruleCode = RULE_CODE_LOOKUP.get(selection.poolType());
        if (ruleCode == null) {
            ruleCode = selection.poolType().name();
        }

        BetTypeRules rules = betTypeRegistry.findRulesByCode(ruleCode).orElse(null);
        if (rules == null) {
            return false;
        }

        List<LegSpec> legs = rules.spec().legs();
        if (!legs.isEmpty()) {
            List<String> allowed = legs.get(0).allowedSelectionMethods();
            if (!allowed.isEmpty()) {
                String requestedFormat = SELECTION_METHOD_CODES.getOrDefault(
                        selection.selectionFormat(),
                        selection.selectionFormat().name().toLowerCase(Locale.ROOT)
                );
                if (!allowed.contains(requestedFormat)) {
                    return false;
                }
            }
        }

        if (rules.unitPrice().isPresent()) {
            BigDecimal unitPrice = rules.unitPrice().orElseThrow();
            if (!isMultipleOf(descriptor.baseStake(), unitPrice)) {
                return false;
            }
        }
        if (!isSelectionShapeValid(selection)) {
            return false;
        }

        BigDecimal expectedTotal = descriptor.baseStake()
                .multiply(descriptor.betUnit())
                .multiply(BigDecimal.valueOf(descriptor.combinationsCount()));
        if (descriptor.totalStake().compareTo(expectedTotal) != 0) {
            return false;
        }

        return true;
    }

    private static boolean isMultipleOf(BigDecimal amount, BigDecimal unit) {
        if (unit.compareTo(BigDecimal.ZERO) <= 0) {
            return false;
        }
        BigDecimal remainder = amount.remainder(unit);
        return remainder.compareTo(BigDecimal.ZERO) == 0;
    }

    private static boolean isSelectionShapeValid(BetSelectionDescriptor selection) {
        String typeCode = BET_TYPE_CODE_LOOKUP.get(selection.poolType());
        if (typeCode == null) {
            return false;
        }
        BetTypeDefinition type = BetTypeDefinition.fromCode(typeCode).orElse(null);
        if (type == null) {
            return false;
        }
        try {
            BetSelectionBitmapCodec.verify(type, selection.selectionFormat(), selection.placeMasks());
            return true;
        } catch (IllegalArgumentException ignored) {
            return false;
        }
    }

    private static Map<BetPoolType, String> createRuleCodeLookup() {
        Map<BetPoolType, String> lookup = new EnumMap<>(BetPoolType.class);
        lookup.put(BetPoolType.ROLL_WIN, "ROLL");
        return lookup;
    }

    private static Map<BetPoolType, String> createBetTypeCodeLookup() {
        Map<BetPoolType, String> lookup = new EnumMap<>(BetPoolType.class);
        lookup.put(BetPoolType.WIN, "WIN");
        lookup.put(BetPoolType.PLACE, "PLA");
        lookup.put(BetPoolType.FORECAST, "FCT");
        lookup.put(BetPoolType.PLACE_FORECAST, "PFT");
        lookup.put(BetPoolType.TIERCE, "TCE");
        lookup.put(BetPoolType.TRIO, "TRI");
        lookup.put(BetPoolType.QUADRO, "QDO");
        lookup.put(BetPoolType.QUARTET, "QTT");
        lookup.put(BetPoolType.TRIPLE_TRIO, "TTT");
        lookup.put(BetPoolType.ROLL_WIN, "ROLL_WIN");
        return lookup;
    }

    private static Map<SelectionFormat, String> createSelectionMethodCodes() {
        Map<SelectionFormat, String> lookup = new HashMap<>();
        lookup.put(SelectionFormat.SIMPLE, "single");
        lookup.put(SelectionFormat.BOX, "box");
        lookup.put(SelectionFormat.BANKER, "banker");
        lookup.put(SelectionFormat.DOUBLE_BANKER, "double_banker");
        lookup.put(SelectionFormat.SYSTEM, "system");
        return lookup;
    }

    private static BetTypeRegistry createDefaultRegistry() {
        YamlBetTypeRegistry registry = new YamlBetTypeRegistry();
        try {
            registry.load("/bet-rules.yaml");
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load bet rules from classpath", e);
        }
        return registry;
    }
}
