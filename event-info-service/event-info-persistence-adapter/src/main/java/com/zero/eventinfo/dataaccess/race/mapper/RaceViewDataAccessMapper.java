package com.zero.eventinfo.dataaccess.race.mapper;

import com.zero.eventinfo.dataaccess.race.entity.RacePoolViewEntity;
import com.zero.eventinfo.dataaccess.race.entity.RaceViewEntity;
import com.zero.eventinfo.domain.model.PoolView;
import com.zero.eventinfo.domain.model.RaceView;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class RaceViewDataAccessMapper {

    public RaceViewEntity toEntity(RaceView view) {
        RaceViewEntity entity = new RaceViewEntity();
        entity.setRaceId(view.raceId());
        entity.setMeetingId(view.meetingId());
        entity.setRaceNumber(view.raceNumber());
        entity.setScheduledStartTime(view.scheduledStartTime());
        entity.setMeetingName(view.meetingName().orElse(null));
        entity.setVenue(view.venue().orElse(null));
        entity.setPhase(view.phase());
        entity.setOpenedAt(view.openedAt().orElse(null));
        entity.setClosedAt(view.closedAt().orElse(null));
        entity.setCancelledAt(view.cancelledAt().orElse(null));
        entity.setCancellationReason(view.cancellationReason().orElse(null));
        entity.setOfficialOutcome(view.officialOutcome().orElse(null));
        entity.setResultPublishedAt(view.resultPublishedAt().orElse(null));
        entity.setTotalStakeCents(view.totalStakeCents());
        entity.setTotalPayoutCents(view.totalPayoutCents());
        entity.setTotalWalletCreditsCents(view.totalWalletCreditsCents());
        entity.setUpdatedAt(view.updatedAt());

        List<RacePoolViewEntity> pools = view.pools().stream()
                .map(pool -> {
                    RacePoolViewEntity poolEntity = new RacePoolViewEntity();
                    poolEntity.setPoolId(pool.poolId());
                    poolEntity.setPoolCode(pool.poolCode());
                    poolEntity.setTotalStakeCents(pool.totalStakeCents());
                    poolEntity.setTotalsUpdatedAt(pool.totalsUpdatedAt());
                    poolEntity.setDeclaredDividendCents(pool.declaredDividendCents());
                    poolEntity.setDeclaredDividendAt(pool.declaredDividendAt());
                    poolEntity.setSettledPayoutCents(pool.settledPayoutCents());
                    poolEntity.setSettlementUpdatedAt(pool.settlementUpdatedAt());
                    poolEntity.setSelectionTotalsCents(pool.selectionTotalsCents());
                    return poolEntity;
                })
                .toList();
        entity.setPools(pools);
        return entity;
    }

    public RaceView toDomain(RaceViewEntity entity) {
        List<PoolView> poolViews = entity.getPools().stream()
                .map(poolEntity -> {
                    PoolView pool = PoolView.create(poolEntity.getPoolId(), poolEntity.getPoolCode());
                    if (poolEntity.getTotalsUpdatedAt() != null) {
                        pool.updateTotals(poolEntity.getTotalStakeCents(), poolEntity.getTotalsUpdatedAt());
                    }
                    if (poolEntity.getDeclaredDividendAt() != null) {
                        pool.declareDividend(poolEntity.getDeclaredDividendCents(), poolEntity.getDeclaredDividendAt());
                    }
                    if (poolEntity.getSettlementUpdatedAt() != null) {
                        pool.applySettledPayout(poolEntity.getSettledPayoutCents(), poolEntity.getSettlementUpdatedAt());
                    }
                    if (poolEntity.getTotalsUpdatedAt() != null) {
                        poolEntity.getSelectionTotalsCents().forEach((selectionKey, totalCents) ->
                                pool.updateSelectionTotal(selectionKey, totalCents, poolEntity.getTotalsUpdatedAt()));
                    }
                    return pool;
                })
                .toList();

        return RaceView.restore(
                entity.getRaceId(),
                entity.getMeetingId(),
                entity.getRaceNumber(),
                entity.getScheduledStartTime(),
                entity.getMeetingName(),
                entity.getVenue(),
                entity.getPhase(),
                entity.getOpenedAt(),
                entity.getClosedAt(),
                entity.getCancelledAt(),
                entity.getCancellationReason(),
                entity.getOfficialOutcome(),
                entity.getResultPublishedAt(),
                entity.getTotalStakeCents(),
                entity.getTotalPayoutCents(),
                entity.getTotalWalletCreditsCents(),
                entity.getUpdatedAt(),
                poolViews
        );
    }
}
