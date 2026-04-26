package com.zero.wagering.application.web;

import com.zero.common.domain.bets.Bet;
import com.zero.wagering.domain.application.service.BetEntryCommand;
import com.zero.wagering.domain.application.service.BetSelectionCommand;
import com.zero.wagering.domain.application.service.PlaceBetCommand;
import com.zero.wagering.domain.application.service.PlaceBetResult;
import com.zero.wagering.domain.application.service.WageringTicket;

import java.util.List;
import java.util.Map;

public final class PlaceBetDtoMapper {

    private PlaceBetDtoMapper() {
    }

    static PlaceBetCommand toCommand(PlaceBetRequestDto dto) {
        List<BetEntryCommand> entries = dto.bets().stream()
                .map(PlaceBetDtoMapper::toCommand)
                .toList();
        return new PlaceBetCommand(
                dto.ticketId(),
                dto.requestId(),
                dto.correlationId(),
                dto.accountId(),
                dto.channel(),
                dto.currency(),
                entries
        );
    }

    static PlaceBetResponseDto toResponse(PlaceBetResult result) {
        List<AcceptedBetDto> accepted = result.acceptedBets().stream()
                .map(PlaceBetDtoMapper::toDto)
                .toList();
        return new PlaceBetResponseDto(
                result.ticketId(),
                result.correlationId(),
                result.acceptedAt(),
                result.status(),
                result.acceptedCount(),
                result.rejectedCount(),
                accepted
        );
    }

    public static PlaceBetResponseDto fromTicket(WageringTicket ticket) {
        List<AcceptedBetDto> accepted = ticket.acceptedBets().stream()
                .map(PlaceBetDtoMapper::toDto)
                .toList();
        return new PlaceBetResponseDto(
                ticket.ticketId(),
                ticket.correlationId(),
                ticket.createdAt(),
                ticket.status(),
                ticket.acceptedCount(),
                ticket.rejectedCount(),
                accepted
        );
    }

    private static BetEntryCommand toCommand(BetEntryDto dto) {
        BetSelectionDto selection = dto.selection();
        Map<String, String> metadata = selection.metadata() == null ? Map.of() : selection.metadata();
        BetSelectionCommand selectionCommand = new BetSelectionCommand(
                selection.poolType(),
                selection.selectionFormat(),
                selection.placeMasks(),
                null,
                metadata
        );
        return new BetEntryCommand(
                dto.betId(),
                dto.poolId(),
                dto.betUnit(),
                dto.baseStake(),
                dto.combinationsCount(),
                dto.totalStake(),
                selectionCommand
        );
    }

    private static AcceptedBetDto toDto(Bet bet) {
        return new AcceptedBetDto(
                bet.betId(),
                bet.poolId(),
                bet.selections().isEmpty() ? null : SelectionDisplayMapper.toDisplay(bet.selections().get(0)),
                bet.totalStake(),
                bet.status().name(),
                bet.createdAt()
        );
    }
}
