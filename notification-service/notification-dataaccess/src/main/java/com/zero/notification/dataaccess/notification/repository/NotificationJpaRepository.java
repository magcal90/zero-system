package com.zero.notification.dataaccess.notification.repository;

import com.zero.notification.dataaccess.notification.entity.NotificationEntity;
import com.zero.notification.domain.model.NotificationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface NotificationJpaRepository extends JpaRepository<NotificationEntity, UUID> {
    List<NotificationEntity> findByStatus(NotificationStatus status);
}
