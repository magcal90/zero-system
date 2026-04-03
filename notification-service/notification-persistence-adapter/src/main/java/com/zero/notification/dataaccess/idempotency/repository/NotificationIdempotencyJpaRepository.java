package com.zero.notification.dataaccess.idempotency.repository;

import com.zero.notification.dataaccess.idempotency.entity.NotificationIdempotencyEntity;
import com.zero.notification.domain.model.NotificationChannel;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface NotificationIdempotencyJpaRepository extends JpaRepository<NotificationIdempotencyEntity, Long> {

    Optional<NotificationIdempotencyEntity> findByEventIdAndChannelAndRecipient(String eventId,
                                                                                 NotificationChannel channel,
                                                                                 String recipient);
}
