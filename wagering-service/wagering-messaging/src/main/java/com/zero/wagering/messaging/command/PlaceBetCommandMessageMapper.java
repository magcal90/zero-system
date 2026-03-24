package com.zero.wagering.messaging.command;

import com.zero.wagering.domain.application.service.BetEntryCommand;
import com.zero.wagering.domain.application.service.BetSelectionCommand;
import com.zero.wagering.domain.application.service.PlaceBetCommand;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public final class PlaceBetCommandMessageMapper {

    private PlaceBetCommandMessageMapper() {
    }

    public static PlaceBetCommand toDomain(PlaceBetCommandMessage message) {
        List<BetEntryCommand> bets = message.bets() == null
                ? List.of()
                : message.bets().stream()
                .map(PlaceBetCommandMessageMapper::toBetEntryCommand)
                .collect(Collectors.toList());

        return new PlaceBetCommand(
                trimToNull(message.ticketId()),
                trimToNull(message.requestId()),
                trimToNull(message.correlationId()),
                requiredText(message.accountId(), "accountId"),
                requiredText(message.channel(), "channel"),
                requiredText(message.currency(), "currency"),
                bets
        );
    }

    private static BetEntryCommand toBetEntryCommand(PlaceBetCommandMessage.BetEntryMessage dto) {
        if (dto == null) {
            throw new IllegalArgumentException("bets entry must not be null");
        }
        BetSelectionCommand selection = toSelection(dto.selection());
        return new BetEntryCommand(
                trimToNull(dto.betId()),
                requiredText(dto.poolId(), "poolId"),
                required(dto.betUnit(), "betUnit"),
                required(dto.baseStake(), "baseStake"),
                requiredInt(dto.combinationsCount(), "combinationsCount"),
                required(dto.totalStake(), "totalStake"),
                selection
        );
    }

    private static BetSelectionCommand toSelection(PlaceBetCommandMessage.BetSelectionMessage selection) {
        if (selection == null) {
            throw new IllegalArgumentException("selection must not be null");
        }
        List<Long> masks = selection.placeMasks() == null ? List.of() : selection.placeMasks();
        Map<String, String> metadata = selection.metadata() == null
                ? Map.of()
                : selection.metadata().entrySet().stream()
                .collect(Collectors.toUnmodifiableMap(
                        Map.Entry::getKey,
                        entry -> entry.getValue() == null ? "" : entry.getValue().toString()
                ));
        return new BetSelectionCommand(
                required(selection.poolType(), "selection.poolType"),
                required(selection.selectionFormat(), "selection.selectionFormat"),
                masks,
                selection.lineCount(),
                metadata
        );
    }

    private static <T> T required(T value, String field) {
        if (value == null) {
            throw new IllegalArgumentException(field + " must not be null");
        }
        return value;
    }

    private static String requiredText(String value, String field) {
        String normalized = trimToNull(value);
        if (normalized == null) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return normalized;
    }

    private static BigDecimal required(BigDecimal value, String field) {
        if (value == null) {
            throw new IllegalArgumentException(field + " must not be null");
        }
        return value;
    }

    private static int requiredInt(Integer value, String field) {
        if (value == null) {
            throw new IllegalArgumentException(field + " must not be null");
        }
        return value;
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
