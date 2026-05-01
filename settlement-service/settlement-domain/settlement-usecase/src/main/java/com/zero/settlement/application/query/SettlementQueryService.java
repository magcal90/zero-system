package com.zero.settlement.application.query;

import com.zero.settlement.application.port.output.SettlementQueryReadPort;
import org.springframework.stereotype.Service;

@Service
public class SettlementQueryService {

    private final SettlementQueryReadPort settlementQueryReadPort;

    public SettlementQueryService(SettlementQueryReadPort settlementQueryReadPort) {
        this.settlementQueryReadPort = settlementQueryReadPort;
    }

    public SettlementView getByPoolId(String poolId) {
        return settlementQueryReadPort.findLatestByPoolId(poolId);
    }

    public SettlementView getBySettlementId(String settlementId) {
        return settlementQueryReadPort.findBySettlementId(settlementId);
    }

    public SettlementView getByBetId(String betId) {
        return settlementQueryReadPort.findByBetId(betId);
    }

    public SettlementView getByTicketId(String ticketId) {
        return settlementQueryReadPort.findByTicketId(ticketId);
    }

    public SettlementView getByCorrelationId(String correlationId) {
        return settlementQueryReadPort.findByCorrelationId(correlationId);
    }

    public SettlementView getByRequestId(String requestId) {
        return settlementQueryReadPort.findByCorrelationId(requestId);
    }
}
