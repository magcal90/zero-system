package com.zero.settlement.application.port.output;

import com.zero.settlement.application.query.SettlementView;

public interface SettlementQueryReadPort {

    SettlementView findLatestByPoolId(String poolId);

    SettlementView findBySettlementId(String settlementId);

    SettlementView findByBetId(String betId);

    SettlementView findByTicketId(String ticketId);

    SettlementView findByCorrelationId(String correlationId);
}
