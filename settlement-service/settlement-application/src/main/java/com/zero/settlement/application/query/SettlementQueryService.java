package com.zero.settlement.application.query;

import com.zero.settlement.dataaccess.BetSettlementEntity;
import com.zero.settlement.dataaccess.BetSettlementJpaRepository;
import com.zero.settlement.dataaccess.SettlementSummaryEntity;
import com.zero.settlement.dataaccess.SettlementSummaryJpaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class SettlementQueryService {

    private final SettlementSummaryJpaRepository summaryRepository;
    private final BetSettlementJpaRepository betSettlementRepository;

    public SettlementQueryService(SettlementSummaryJpaRepository summaryRepository,
                                  BetSettlementJpaRepository betSettlementRepository) {
        this.summaryRepository = summaryRepository;
        this.betSettlementRepository = betSettlementRepository;
    }

    @Transactional(readOnly = true)
    public SettlementView getByPoolId(String poolId) {
        SettlementSummaryEntity summary = summaryRepository.findTopByPoolIdOrderByCompletedAtDesc(poolId)
                .orElseThrow(() -> new SettlementNotFoundException("No settlement found for pool %s".formatted(poolId)));
        return toView(summary);
    }

    @Transactional(readOnly = true)
    public SettlementView getBySettlementId(String settlementId) {
        SettlementSummaryEntity summary = summaryRepository.findById(settlementId)
                .orElseThrow(() -> new SettlementNotFoundException("Settlement %s not found".formatted(settlementId)));
        return toView(summary);
    }

    @Transactional(readOnly = true)
    public SettlementView getByBetId(String betId) {
        BetSettlementEntity betSettlement = betSettlementRepository.findTopByBetIdOrderBySettledAtDesc(betId)
                .orElseThrow(() -> new SettlementNotFoundException("No settlement found for bet %s".formatted(betId)));
        return getBySettlementId(betSettlement.getSettlementId());
    }

    @Transactional(readOnly = true)
    public SettlementView getByTicketId(String ticketId) {
        BetSettlementEntity betSettlement = betSettlementRepository.findTopByTicketIdOrderBySettledAtDesc(ticketId)
                .orElseThrow(() -> new SettlementNotFoundException("No settlement found for ticket %s".formatted(ticketId)));
        return getBySettlementId(betSettlement.getSettlementId());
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
