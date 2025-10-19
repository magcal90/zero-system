package com.zero.notification.domain.spi;

import com.zero.notification.domain.model.Notification;
import com.zero.notification.domain.model.NotificationStatus;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface NotificationRepository {
    Notification save(Notification notification);

    Optional<Notification> findById(UUID notificationId);

    List<Notification> findByStatus(NotificationStatus status);
}
