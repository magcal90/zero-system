package com.zero.wagering.application.web;

import java.util.List;

public record WageringTicketHistoryResponse(
        PageMetadata page,
        List<TicketViewDto> tickets) {

    public record PageMetadata(int page, int size, long totalTickets, boolean hasNext) {
    }
}
