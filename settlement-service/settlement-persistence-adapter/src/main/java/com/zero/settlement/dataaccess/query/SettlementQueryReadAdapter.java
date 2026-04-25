package com.zero.settlement.dataaccess.query;

import com.zero.settlement.application.port.output.SettlementQueryReadPort;
import com.zero.settlement.application.query.SettlementBetView;
import com.zero.settlement.application.query.SettlementNotFoundException;
import com.zero.settlement.application.query.SettlementView;
import com.zero.settlement.dataaccess.BetSettlementEntity;
import com.zero.settlement.dataaccess.BetSettlementJpaRepository;
import com.zero.settlement.dataaccess.SettlementSummaryEntity;
import com.zero.settlement.dataaccess.SettlementSummaryJpaRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
public class SettlementQueryReadAdapter implements SettlementQueryReadPort {

    private final SettlementSummaryJpaRepository summaryRepository;
    private final BetSettlementJpaRepository betSettlementRepository;

    public SettlementQueryReadAdapter(SettlementSummaryJpaRepository summaryRepository,
                                      BetSettlementJpaRepository betSettlementRepository) {
        this.summaryRepository = summaryRepository;
        this.betSettlementRepository = betSettlementRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public SettlementView findLatestByPoolId(String poolId) {
        SettlementSummaryEntity summary = summaryRepository.findTopByPoolIdOrderByCompletedAtDesc(poolId)
                .orElseThrow(() -> new SettlementNotFoundException("No settlement found for pool %s".formatted(poolId)));
        return toView(summary);
    }

    @Override
    @Transactional(readOnly = true)
    public SettlementView findBySettlementId(String settlementId) {
        SettlementSummaryEntity summary = summaryRepository.findById(settlementId)
                .orElseThrow(() -> new SettlementNotFoundException("Settlement %s not found".formatted(settlementId)));
        return toView(summary);
    }

    @Override
    @Transactional(readOnly = true)
    public SettlementView findByBetId(String betId) {
        BetSettlementEntity betSettlement = betSettlementRepository.findTopByBetIdOrderBySettledAtDesc(betId)
                .orElseThrow(() -> new SettlementNotFoundException("No settlement found for bet %s".formatted(betId)));
        return findBySettlementId(betSettlement.getSettlementId());
    }

    @Override
    @Transactional(readOnly = true)
    public SettlementView findByTicketId(String ticketId) {
        BetSettlementEntity betSettlement = betSettlementRepository.findTopByTicketIdOrderBySettledAtDesc(ticketId)
                .orElseThrow(() -> new SettlementNotFoundException("No settlement found for ticket %s".formatted(ticketId)));
        return findBySettlementId(betSettlement.getSettlementId());
    }

    @Override
    @Transactional(readOnly = true)
    public SettlementView findByCorrelationId(String correlationId) {
        BetSettlementEntity betSettlement = betSettlementRepository.findTopByCorrelationIdOrderBySettledAtDesc(correlationId)
                .orElseThrow(() -> new SettlementNotFoundException("No settlement found for correlation %s".formatted(correlationId)));
        return findBySettlementId(betSettlement.getSettlementId());
    }

    private SettlementView toView(SettlementSummaryEntity summary) {
        List<BetSettlementEntity> betEntities = betSettlementRepository.findBySettlementIdOrderBySettledAtAsc(summary.getSettlementId());
        List<SettlementBetView> bets = betEntities.stream()
                .map(this::toView)
                .toList();
        return new SettlementView(
                summary.getSettlementId(),
                summary.getPoolId(),
                summary.getTotalPayout(),
                summary.getTotalBets(),
                summary.getCompletedAt(),
                summary.getCurrency(),
                bets
        );
    }

    private SettlementBetView toView(BetSettlementEntity entity) {
        return new SettlementBetView(
                entity.getBetId(),
                entity.getStatus(),
                entity.getPayout(),
                entity.getRefund(),
                entity.getSettledAt(),
                entity.getCurrency()
        );
    }
}
