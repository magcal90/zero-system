package com.zero.notification.dataaccess.notification.adapter;

import com.zero.notification.dataaccess.notification.entity.NotificationEntity;
import com.zero.notification.dataaccess.notification.mapper.NotificationDataAccessMapper;
import com.zero.notification.dataaccess.notification.repository.NotificationJpaRepository;
import com.zero.notification.domain.model.Notification;
import com.zero.notification.domain.model.NotificationStatus;
import com.zero.notification.domain.spi.NotificationRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
public class NotificationRepositoryAdapter implements NotificationRepository {

    private final NotificationJpaRepository jpaRepository;
    private final NotificationDataAccessMapper mapper;

    public NotificationRepositoryAdapter(NotificationJpaRepository jpaRepository,
                                         NotificationDataAccessMapper mapper) {
        this.jpaRepository = jpaRepository;
        this.mapper = mapper;
    }

    @Override
    @Transactional
    public Notification save(Notification notification) {
        NotificationEntity entity = mapper.toEntity(notification);
        NotificationEntity persisted = jpaRepository.save(entity);
        return mapper.toDomain(persisted);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Notification> findById(UUID notificationId) {
        return jpaRepository.findById(notificationId).map(mapper::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Notification> findByStatus(NotificationStatus status) {
        return jpaRepository.findByStatus(status).stream()
                .map(mapper::toDomain)
                .toList();
    }
}
