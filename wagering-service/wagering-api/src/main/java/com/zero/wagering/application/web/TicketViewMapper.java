package com.zero.wagering.application.web;

import com.zero.common.domain.bets.Bet;
import com.zero.common.domain.bets.BetStatus;
import com.zero.wagering.domain.application.service.WageringTicket;

import java.util.List;

final class TicketViewMapper {

    private TicketViewMapper() {
    }

    static TicketViewDto toView(WageringTicket ticket) {
        List<TicketViewDto.BetViewDto> bets = ticket.acceptedBets().stream()
                .filter(bet -> bet.status() == BetStatus.ACCEPTED || bet.status() == BetStatus.PENDING)
                .map(TicketViewMapper::toBetView)
                .toList();
        return new TicketViewDto(
                ticket.ticketId(),
                ticket.requestId(),
                ticket.correlationId(),
                ticket.accountId(),
                ticket.channel(),
                ticket.currency(),
                ticket.createdAt(),
                ticket.status().name(),
                ticket.acceptedCount(),
                ticket.rejectedCount(),
                bets
        );
    }

    private static TicketViewDto.BetViewDto toBetView(Bet bet) {
        var selection = bet.selections().isEmpty() ? null : bet.selections().get(0);
        return new TicketViewDto.BetViewDto(
                bet.betId(),
                bet.poolId(),
                selection == null ? null : selection.selectionFormat().name(),
                selection == null ? List.of() : selection.placeMasks(),
                SelectionDisplayMapper.toDisplay(selection),
                bet.betUnit(),
                bet.totalStake()
        );
    }
}
