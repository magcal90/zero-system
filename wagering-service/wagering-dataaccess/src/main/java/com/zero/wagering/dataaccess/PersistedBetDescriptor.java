package com.zero.wagering.dataaccess;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility;
import com.zero.common.domain.bets.BetPoolType;
import com.zero.common.domain.bets.SelectionFormat;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@JsonAutoDetect(fieldVisibility = Visibility.ANY)
class PersistedBetDescriptor {

    private String betId;
    private String poolId;
    private BigDecimal stakeFraction;
    private BigDecimal baseStake;
    private int combinationsCount;
    private BigDecimal totalStake;
    private PersistedBetSelectionDescriptor selection;

    PersistedBetDescriptor() {
    }

    PersistedBetDescriptor(String betId,
                           String poolId,
                           BigDecimal stakeFraction,
                           BigDecimal baseStake,
                           int combinationsCount,
                           BigDecimal totalStake,
                           PersistedBetSelectionDescriptor selection) {
        this.betId = betId;
        this.poolId = poolId;
        this.stakeFraction = stakeFraction;
        this.baseStake = baseStake;
        this.combinationsCount = combinationsCount;
        this.totalStake = totalStake;
        this.selection = selection;
    }

    String betId() {
        return betId;
    }

    String poolId() {
        return poolId;
    }

    BigDecimal stakeFraction() {
        return stakeFraction;
    }

    BigDecimal baseStake() {
        return baseStake;
    }

    int combinationsCount() {
        return combinationsCount;
    }

    BigDecimal totalStake() {
        return totalStake;
    }

    PersistedBetSelectionDescriptor selection() {
        return selection;
    }

    @JsonAutoDetect(fieldVisibility = Visibility.ANY)
    static final class PersistedBetSelectionDescriptor {

        private BetPoolType poolType;
        private SelectionFormat selectionFormat;
        private List<Long> placeMasks;
        private Integer lineCount;
        private Map<String, String> metadata;

        PersistedBetSelectionDescriptor() {
        }

        PersistedBetSelectionDescriptor(BetPoolType poolType,
                                        SelectionFormat selectionFormat,
                                        List<Long> placeMasks,
                                        Integer lineCount,
                                        Map<String, String> metadata) {
            this.poolType = poolType;
            this.selectionFormat = selectionFormat;
            this.placeMasks = placeMasks;
            this.lineCount = lineCount;
            this.metadata = metadata;
        }

        BetPoolType poolType() {
            return poolType;
        }

        SelectionFormat selectionFormat() {
            return selectionFormat;
        }

        List<Long> placeMasks() {
            return placeMasks;
        }

        Integer lineCount() {
            return lineCount;
        }

        Map<String, String> metadata() {
            return metadata;
        }
    }
}
