package com.zero.settlement.dataaccess;

import com.zero.common.domain.bets.CanonicalSelectionRef;
import com.zero.settlement.domain.application.service.SettlementRepository;
import com.zero.settlement.domain.application.service.model.SettledBetBasis;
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
                bet.correlationId(),
                bet.payoutChannel(),
                bet.bettorFinality(),
                bet.rollBet(),
                bet.legNumber(),
                bet.totalLegs(),
                bet.poolId(),
                bet.selectionIndex(),
                bet.selectionKey(),
                selectionMask(bet.selectionRef(), 1),
                selectionMask(bet.selectionRef(), 2),
                selectionMask(bet.selectionRef(), 3),
                selectionMask(bet.selectionRef(), 4),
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
    public List<SettledBetBasis> findSettledBetsByPoolIdAndDividendVersion(String poolId, int dividendVersion) {
        return betSettlementRepository.findByPoolIdAndDividendVersionOrderByBetIdAsc(poolId, dividendVersion).stream()
                .map(this::toSettledBasis)
                .toList();
    }

    @Override
    public boolean hasSettledBetsForPoolAndDividendVersion(String poolId, int dividendVersion) {
        return betSettlementRepository.existsByPoolIdAndDividendVersion(poolId, dividendVersion);
    }

    @Override
    public void recordSettlement(String settlementId,
                                 String poolId,
                                 String raceId,
                                 List<SettlementBet> bets,
                                 List<BetSettlementOutcome> outcomes,
                                 java.math.BigDecimal totalPayout,
                                 String currency,
                                 Instant settledAt,
                                 int resultVersion,
                                 int dividendVersion,
                                 int previousDividendVersion) {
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
                    bet.ticketId(),
                    bet.accountId(),
                    bet.correlationId(),
                    bet.payoutChannel(),
                    bet.bettorFinality(),
                    poolId,
                    raceId,
                    bet.selectionIndex(),
                    bet.selectionKey(),
                    selectionMask(bet.selectionRef(), 1),
                    selectionMask(bet.selectionRef(), 2),
                    selectionMask(bet.selectionRef(), 3),
                    selectionMask(bet.selectionRef(), 4),
                    bet.stake().setScale(2, RoundingMode.HALF_UP),
                    resultVersion,
                    dividendVersion,
                    previousDividendVersion,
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
                entity.getCorrelationId(),
                entity.getPoolId(),
                entity.getSelectionIndex(),
                entity.getSelectionKey(),
                selectionRef(entity.getSelectionMask1(), entity.getSelectionMask2(), entity.getSelectionMask3(), entity.getSelectionMask4(), entity.getSelectionKey()),
                entity.getStake(),
                entity.getCurrency(),
                entity.getPayoutChannel(),
                entity.getBettorFinality(),
                entity.isRollBet(),
                entity.getLegNumber(),
                entity.getTotalLegs()
        );
    }

    private long selectionMask(CanonicalSelectionRef selectionRef, int position) {
        if (selectionRef == null) {
            return 0L;
        }
        return switch (position) {
            case 1 -> selectionRef.selectionMask1();
            case 2 -> selectionRef.selectionMask2();
            case 3 -> selectionRef.selectionMask3();
            case 4 -> selectionRef.selectionMask4();
            default -> 0L;
        };
    }

    private CanonicalSelectionRef selectionRef(long selectionMask1,
                                               long selectionMask2,
                                               long selectionMask3,
                                               long selectionMask4,
                                               String selectionKey) {
        if (selectionMask1 != 0L || selectionMask2 != 0L || selectionMask3 != 0L || selectionMask4 != 0L) {
            return new CanonicalSelectionRef(
                    selectionMask1,
                    selectionMask2,
                    selectionMask3,
                    selectionMask4,
                    selectionMask2 != 0L || selectionMask3 != 0L || selectionMask4 != 0L
            );
        }
        return CanonicalSelectionRef.fromSelectionKey(selectionKey).orElse(null);
    }

    private SettledBetBasis toSettledBasis(BetSettlementEntity entity) {
        return new SettledBetBasis(
                entity.getBetId(),
                entity.getTicketId(),
                entity.getAccountId(),
                entity.getPayoutChannel(),
                entity.getBettorFinality(),
                entity.getPoolId(),
                entity.getRaceId(),
                entity.getSelectionIndex(),
                entity.getSelectionKey(),
                entity.getSelectionMask1(),
                entity.getSelectionMask2(),
                entity.getSelectionMask3(),
                entity.getSelectionMask4(),
                entity.getStake(),
                entity.getPayout(),
                entity.getRefund(),
                entity.getCurrency(),
                entity.getResultVersion(),
                entity.getDividendVersion(),
                entity.getPreviousDividendVersion()
        );
    }
}
