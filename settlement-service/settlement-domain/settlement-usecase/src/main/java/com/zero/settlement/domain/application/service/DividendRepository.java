package com.zero.settlement.domain.application.service;

import com.zero.settlement.domain.application.service.model.DividendRecord;

/**
 * Persistence port for storing declared dividends.
 */
public interface DividendRepository {

    void save(DividendRecord record);
}
