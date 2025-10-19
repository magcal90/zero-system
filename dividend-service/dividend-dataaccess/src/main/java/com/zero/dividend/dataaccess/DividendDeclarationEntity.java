package com.zero.dividend.dataaccess;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

@Entity
@Table(name = "dividend_declaration")
class DividendDeclarationEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String poolId;

    @Column(nullable = false)
    private String raceId;

    @Column(nullable = false)
    private Instant declaredAt;

    @Convert(converter = IntegerBigDecimalMapConverter.class)
    @Column(columnDefinition = "TEXT")
    private Map<Integer, BigDecimal> dividends;

    private String ruleVersion;
    private String roundingMode;

    @Column(length = 3)
    private String currency;

    @Column(name = "carry_forward_amount", precision = 19, scale = 2)
    private BigDecimal carryForwardAmount;

    @Column(name = "carry_forward")
    private boolean carryForward;

    protected DividendDeclarationEntity() {
    }

    DividendDeclarationEntity(String poolId,
                              String raceId,
                              Instant declaredAt,
                              Map<Integer, BigDecimal> dividends,
                              String ruleVersion,
                              String roundingMode,
                              String currency,
                              BigDecimal carryForwardAmount,
                              boolean carryForward) {
        this.poolId = poolId;
        this.raceId = raceId;
        this.declaredAt = declaredAt;
        this.dividends = dividends;
        this.ruleVersion = ruleVersion;
        this.roundingMode = roundingMode;
        this.currency = currency;
        this.carryForwardAmount = carryForwardAmount;
        this.carryForward = carryForward;
    }

    BigDecimal getCarryForwardAmount() {
        return carryForwardAmount;
    }

    boolean isCarryForward() {
        return carryForward;
    }
}
