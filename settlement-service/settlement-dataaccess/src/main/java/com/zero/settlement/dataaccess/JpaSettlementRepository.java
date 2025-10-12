package com.zero.settlement.dataaccess;

import com.zero.settlement.domain.application.service.SettlementRepository;
import com.zero.settlement.domain.core.BetSettlementOutcome;
import com.zero.settlement.domain.core.SettlementBet;
import org.springframework.stereotype.Repository;

import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.Map;

@Repository
class JpaSettlementRepository implements SettlementRepository {

    private final BetJpaRepository betRepository;
    private final BetSettlementJpaRepository betSettlementRepository;
    private final SettlementSummaryJpaRepository summaryRepository;

    JpaSettlementRepository(BetJpaRepository betRepository,
                            BetSettlementJpaRepository betSettlementRepository,
                            SettlementSummaryJpaRepository summaryRepository) {
        this.betRepository = betRepository;
        this.betSettlementRepository = betSettlementRepository;
        this.summaryRepository = summaryRepository;
    }

    @Override
    public void saveBet(SettlementBet bet) {
        BetEntity entity = new BetEntity(
                bet.betId(),
                bet.ticketId(),
                bet.accountId(),
                bet.poolId(),
                bet.selectionIndex(),
                bet.stake().setScale(2, RoundingMode.HALF_UP),
                bet.currency()
        );
        betRepository.save(entity);
    }

    @Override
    public List<SettlementBet> findBetsByPoolId(String poolId) {
        return betRepository.findByPoolId(poolId).stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    public void recordSettlement(String settlementId,
                                 String poolId,
                                 List<SettlementBet> bets,
                                 List<BetSettlementOutcome> outcomes,
                                 java.math.BigDecimal totalPayout,
                                 String currency,
                                 Instant settledAt) {
        summaryRepository.save(new SettlementSummaryEntity(
                settlementId,
                poolId,
                totalPayout,
                (long) outcomes.size(),
                settledAt,
                currency
        ));

        Map<String, SettlementBet> betIndex = bets.stream()
                .collect(java.util.stream.Collectors.toMap(SettlementBet::betId, bet -> bet));

        for (BetSettlementOutcome outcome : outcomes) {
            SettlementBet bet = betIndex.get(outcome.betId());
            if (bet == null) {
                continue;
            }
            BetSettlementEntity settlement = new BetSettlementEntity(
                    settlementId,
                    outcome.betId(),
                    outcome.status().name(),
                    outcome.payout().setScale(2, RoundingMode.HALF_UP),
                    outcome.refund().setScale(2, RoundingMode.HALF_UP),
                    outcome.settledAt(),
                    currency != null ? currency : bet.currency()
            );
            betSettlementRepository.save(settlement);
            if (betRepository.existsById(outcome.betId())) {
                betRepository.deleteById(outcome.betId());
            }
        }
    }

    private SettlementBet toDomain(BetEntity entity) {
        return new SettlementBet(
                entity.getBetId(),
                entity.getTicketId(),
                entity.getAccountId(),
                entity.getPoolId(),
                entity.getSelectionIndex(),
                entity.getStake(),
                entity.getCurrency()
        );
    }
}
