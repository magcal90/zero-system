package com.zero.settlement.dataaccess;

import com.zero.settlement.domain.application.service.DividendRepository;
import com.zero.settlement.domain.application.service.model.DividendRecord;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Repository;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Temporary in-memory persistence for declared dividends until a JPA implementation is provided.
 */
@Repository
@Primary
class InMemoryDividendRepository implements DividendRepository {

    private final Map<String, DividendRecord> store = new ConcurrentHashMap<>();

    @Override
    public void save(DividendRecord record) {
        store.put(record.dividendId(), record);
    }

    @Override
    public List<DividendRecord> findByRaceId(String raceId) {
        return store.values().stream()
                .filter(record -> record.raceId().equals(raceId))
                .sorted(Comparator.comparing(DividendRecord::declaredAt))
                .toList();
    }
}
