package com.zero.pool.dataaccess;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import com.zero.common.domain.events.bets.BetPlacedData;
import com.zero.pool.domain.application.service.PendingBetRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.time.Instant;
import java.util.Optional;

@Repository
class JpaPendingBetRepository implements PendingBetRepository {

    private static final Logger log = LoggerFactory.getLogger(JpaPendingBetRepository.class);

    private final PendingBetJpaRepository jpaRepository;
    private final ObjectMapper objectMapper;

    JpaPendingBetRepository(PendingBetJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
        this.objectMapper = JsonMapper.builder().findAndAddModules().build();
    }

    @Override
    public void save(BetPlacedData betPlacedData) {
        if (betPlacedData == null || betPlacedData.betId() == null) {
            throw new IllegalArgumentException("betPlacedData missing betId");
        }
        Optional<BetPlacedData> existing = findByBetId(betPlacedData.betId());
        if (existing.isPresent() && isTerminalStatus(existing.get().status())) {
            return;
        }
        String payload = writePayload(betPlacedData);
        PendingBetEntity entity = new PendingBetEntity(
                betPlacedData.betId(),
                betPlacedData.ticketId(),
                payload,
                Instant.now()
        );
        jpaRepository.save(entity);
    }

    @Override
    public Optional<BetPlacedData> findByBetId(String betId) {
        if (betId == null || betId.isBlank()) {
            return Optional.empty();
        }
        return jpaRepository.findById(betId)
                .map(this::readPayload);
    }

    @Override
    public Optional<BetPlacedData> findByTicketId(String ticketId) {
        if (ticketId == null || ticketId.isBlank()) {
            return Optional.empty();
        }
        return jpaRepository.findByTicketId(ticketId)
                .map(this::readPayload);
    }

    @Override
    public void delete(String betId) {
        if (betId == null || betId.isBlank()) {
            return;
        }
        jpaRepository.deleteById(betId);
    }

    private String writePayload(BetPlacedData data) {
        try {
            return objectMapper.writeValueAsString(data);
        } catch (JacksonException e) {
            throw new IllegalStateException("Failed to serialize BetPlacedData %s".formatted(data.betId()), e);
        }
    }

    private BetPlacedData readPayload(PendingBetEntity entity) {
        try {
            return objectMapper.readValue(entity.getPayload(), BetPlacedData.class);
        } catch (JacksonException e) {
            log.error("Failed to deserialize pending bet {}", entity.getBetId(), e);
            throw new IllegalStateException("Failed to deserialize pending bet " + entity.getBetId(), e);
        }
    }

    private boolean isTerminalStatus(String status) {
        if (status == null) {
            return false;
        }
        return "REGISTERED".equalsIgnoreCase(status) || "REJECTED".equalsIgnoreCase(status);
    }
}
