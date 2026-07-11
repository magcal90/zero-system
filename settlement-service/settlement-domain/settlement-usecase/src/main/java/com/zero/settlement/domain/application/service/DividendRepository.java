package com.zero.settlement.domain.application.service;

import com.zero.settlement.domain.application.service.model.DividendRecord;

import java.util.List;

/**
 * Persistence port for storing declared dividends.
 */
public interface DividendRepository {

    void save(DividendRecord record);

    default List<DividendRecord> findByRaceId(String raceId) {
        return List.of();
    }
}
