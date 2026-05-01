package com.zero.eventinfo.application.api.dto;

import com.zero.eventinfo.domain.model.PoolView;
import com.zero.eventinfo.domain.model.RacePhase;
import com.zero.eventinfo.domain.model.RaceView;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record RaceViewResponse(UUID raceId,
                               UUID meetingId,
                               int raceNumber,
                               RacePhase phase,
                               OffsetDateTime scheduledStartTime,
                               String meetingName,
                               String venue,
                               Instant openedAt,
                               Instant closedAt,
                               Instant cancelledAt,
                               String cancellationReason,
                               String officialOutcome,
                               Instant resultPublishedAt,
                               long totalStakeCents,
                               long totalPayoutCents,
                               long totalWalletCreditsCents,
                               Instant updatedAt,
                               List<PoolViewResponse> pools) {

    public static RaceViewResponse from(RaceView view) {
        return new RaceViewResponse(
                view.raceId(),
                view.meetingId(),
                view.raceNumber(),
                view.phase(),
                view.scheduledStartTime(),
                view.meetingName().orElse(null),
                view.venue().orElse(null),
                view.openedAt().orElse(null),
                view.closedAt().orElse(null),
                view.cancelledAt().orElse(null),
                view.cancellationReason().orElse(null),
                view.officialOutcome().orElse(null),
                view.resultPublishedAt().orElse(null),
                view.totalStakeCents(),
                view.totalPayoutCents(),
                view.totalWalletCreditsCents(),
                view.updatedAt(),
                view.pools().stream().map(PoolViewResponse::from).toList()
        );
    }

    public record PoolViewResponse(UUID poolId,
                                   String poolCode,
                                   long totalStakeCents,
                                   Instant totalsUpdatedAt,
                                   long declaredDividendCents,
                                   Map<String, Long> selectionTotalsCents) {
        static PoolViewResponse from(PoolView poolView) {
            return new PoolViewResponse(
                    poolView.poolId(),
                    poolView.poolCode(),
                    poolView.totalStakeCents(),
                    poolView.totalsUpdatedAt(),
                    poolView.declaredDividendCents(),
                    poolView.selectionTotalsCents()
            );
        }
    }
}
