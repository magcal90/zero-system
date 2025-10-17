package com.zero.notification.dataaccess.notification.mapper;

import com.zero.notification.dataaccess.notification.entity.NotificationEntity;
import com.zero.notification.domain.model.Notification;
import org.springframework.stereotype.Component;

@Component
public class NotificationDataAccessMapper {

    public NotificationEntity toEntity(Notification notification) {
        NotificationEntity entity = new NotificationEntity();
        entity.setNotificationId(notification.notificationId());
        entity.setWorkflowId(notification.workflowId());
        entity.setChannel(notification.channel());
        entity.setRecipient(notification.recipient());
        entity.setMessage(notification.message());
        entity.setStatus(notification.status());
        entity.setCreatedAt(notification.createdAt());
        entity.setUpdatedAt(notification.updatedAt());
        entity.setDispatchedAt(notification.dispatchedAt());
        entity.setFailureReason(notification.failureReason());
        return entity;
    }

    public Notification toDomain(NotificationEntity entity) {
        return Notification.restore(
                entity.getNotificationId(),
                entity.getWorkflowId(),
                entity.getChannel(),
                entity.getRecipient(),
                entity.getMessage(),
                entity.getStatus(),
                entity.getCreatedAt(),
                entity.getUpdatedAt(),
                entity.getDispatchedAt(),
                entity.getFailureReason()
        );
    }
}
