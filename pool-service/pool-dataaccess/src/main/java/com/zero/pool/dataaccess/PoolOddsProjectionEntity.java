package com.zero.pool.dataaccess;

import com.zero.pool.domain.application.service.PoolOddsView;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

@Entity
@Table(name = "pool_odds_projection")
class PoolOddsProjectionEntity {

    @Id
    @Column(name = "pool_id", nullable = false, length = 64)
    private String poolId;

    @Column(name = "race_id", nullable = false, length = 64)
    private String raceId;

    @Column(name = "pool_type", nullable = false, length = 32)
    private String poolType;

    @Column(name = "gross_amount", precision = 19, scale = 2, nullable = false)
    private BigDecimal grossAmount;

    @Column(name = "net_amount", precision = 19, scale = 2, nullable = false)
    private BigDecimal netAmount;

    @Column(name = "currency", length = 3, nullable = false)
    private String currency;

    @Convert(converter = SelectionTotalsConverter.class)
    @Column(name = "estimated_dividends", columnDefinition = "TEXT")
    private Map<Integer, BigDecimal> estimatedDividends;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    protected PoolOddsProjectionEntity() {
    }

    PoolOddsProjectionEntity(String poolId,
                             String raceId,
                             String poolType,
                             BigDecimal grossAmount,
                             BigDecimal netAmount,
                             String currency,
                             Map<Integer, BigDecimal> estimatedDividends,
                             Instant updatedAt,
                             Instant expiresAt) {
        this.poolId = poolId;
        this.raceId = raceId;
        this.poolType = poolType;
        this.grossAmount = grossAmount;
        this.netAmount = netAmount;
        this.currency = currency;
        this.estimatedDividends = estimatedDividends;
        this.updatedAt = updatedAt;
        this.expiresAt = expiresAt;
    }

    PoolOddsView toView() {
        return new PoolOddsView(
                poolId,
                raceId,
                poolType,
                grossAmount,
                netAmount,
                currency,
                estimatedDividends,
                updatedAt
        );
    }

    String getPoolId() {
        return poolId;
    }

    String getRaceId() {
        return raceId;
    }

    Instant getExpiresAt() {
        return expiresAt;
    }
}
