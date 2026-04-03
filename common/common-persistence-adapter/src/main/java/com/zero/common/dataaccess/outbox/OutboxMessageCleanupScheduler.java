package com.zero.common.dataaccess.outbox;

import java.time.Instant;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.annotation.Transactional;

/**
 * Periodically prunes published outbox rows.
 */
public class OutboxMessageCleanupScheduler {

    private static final Logger LOGGER = LoggerFactory.getLogger(OutboxMessageCleanupScheduler.class);

    private final OutboxMessageRepository repository;

    public OutboxMessageCleanupScheduler(OutboxMessageRepository repository) {
        this.repository = repository;
    }

    @Scheduled(cron = "0 */15 * * * *")
    @Transactional
    public void purgePublished() {
        repository.findTop100ByStatusOrderByCreatedAtAsc(OutboxMessageStatus.PUBLISHED)
            .forEach(entity -> {
                repository.delete(entity);
                LOGGER.debug("Deleted published outbox message {}", entity.getId());
            });
    }

    public void markFailed(UUID id) {
        repository.updateStatus(id, OutboxMessageStatus.FAILED, Instant.now());
    }
}
