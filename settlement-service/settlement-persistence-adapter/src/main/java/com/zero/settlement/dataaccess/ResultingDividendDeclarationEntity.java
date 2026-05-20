package com.zero.settlement.dataaccess;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "settlement_resulting_dividend_declaration")
class ResultingDividendDeclarationEntity {

    @Id
    private String declarationKey;

    protected ResultingDividendDeclarationEntity() {
    }

    ResultingDividendDeclarationEntity(String poolId, String raceId) {
        this.declarationKey = key(poolId, raceId);
    }

    static String key(String poolId, String raceId) {
        return poolId + ":" + raceId;
    }
}
