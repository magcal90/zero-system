package com.zero.settlement.dataaccess;

import com.zero.settlement.domain.core.resulting.DividendDeclarationLine;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

@Entity
@Table(name = "settlement_declared_dividend")
class DeclaredDividendEntity {

    @Id
    private String dividendId;

    @Column(nullable = false)
    private String poolId;

    @Column(nullable = false)
    private String raceId;

    @Column(length = 64)
    private String poolType;

    @Column(nullable = false)
    private Instant declaredAt;

    @Convert(converter = IntegerBigDecimalMapConverter.class)
    @Column(length = 4000)
    private Map<Integer, BigDecimal> dividends;

    private String ruleVersion;
    private String roundingMode;

    @Column(length = 3)
    private String currency;

    @Column(precision = 19, scale = 2)
    private BigDecimal carryForwardAmount;

    @Column(nullable = false)
    private boolean carryForward;

    @Convert(converter = DividendDeclarationLineListConverter.class)
    @Column(length = 8000)
    private List<DividendDeclarationLine> resultRows;

    @Column(length = 64)
    private String poolOutcome;

    protected DeclaredDividendEntity() {
    }

    DeclaredDividendEntity(String dividendId,
                           String poolId,
                           String raceId,
                           String poolType,
                           Instant declaredAt,
                           Map<Integer, BigDecimal> dividends,
                           String ruleVersion,
                           String roundingMode,
                           String currency,
                           BigDecimal carryForwardAmount,
                           boolean carryForward,
                           List<DividendDeclarationLine> resultRows,
                           String poolOutcome) {
        this.dividendId = dividendId;
        this.poolId = poolId;
        this.raceId = raceId;
        this.poolType = poolType;
        this.declaredAt = declaredAt;
        this.dividends = dividends;
        this.ruleVersion = ruleVersion;
        this.roundingMode = roundingMode;
        this.currency = currency;
        this.carryForwardAmount = carryForwardAmount;
        this.carryForward = carryForward;
        this.resultRows = resultRows;
        this.poolOutcome = poolOutcome;
    }

    String getDividendId() {
        return dividendId;
    }

    String getPoolId() {
        return poolId;
    }

    String getRaceId() {
        return raceId;
    }

    String getPoolType() {
        return poolType;
    }

    Instant getDeclaredAt() {
        return declaredAt;
    }

    Map<Integer, BigDecimal> getDividends() {
        return dividends;
    }

    String getRuleVersion() {
        return ruleVersion;
    }

    String getRoundingMode() {
        return roundingMode;
    }

    String getCurrency() {
        return currency;
    }

    BigDecimal getCarryForwardAmount() {
        return carryForwardAmount;
    }

    boolean isCarryForward() {
        return carryForward;
    }

    List<DividendDeclarationLine> getResultRows() {
        return resultRows;
    }

    String getPoolOutcome() {
        return poolOutcome;
    }
}
