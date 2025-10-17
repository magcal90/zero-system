package com.zero.notification.application.service.dispatch;

import com.zero.notification.domain.model.Notification;
import com.zero.notification.domain.model.NotificationChannel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class DefaultNotificationDispatcher implements NotificationDispatcher {

    private static final Logger log = LoggerFactory.getLogger(DefaultNotificationDispatcher.class);
    private final Map<NotificationChannel, NotificationChannelAdapter> adapters;

    public DefaultNotificationDispatcher(List<NotificationChannelAdapter> adapters) {
        Objects.requireNonNull(adapters, "adapters must not be null");
        Map<NotificationChannel, NotificationChannelAdapter> adapterMap = new EnumMap<>(NotificationChannel.class);
        adapters.forEach(adapter -> adapterMap.put(adapter.channel(), adapter));
        this.adapters = Map.copyOf(adapterMap);
    }

    @Override
    public DispatchOutcome dispatch(Notification notification) {
        NotificationChannelAdapter adapter = adapters.get(notification.channel());
        if (adapter == null) {
            String reason = "No adapter registered for channel " + notification.channel();
            log.warn(reason);
            return DispatchOutcome.failure(reason);
        }
        try {
            adapter.send(notification);
            return DispatchOutcome.success();
        } catch (NotificationDispatchException ex) {
            log.error("Failed to dispatch notification {} via {}: {}",
                    notification.notificationId(), notification.channel(), ex.getMessage());
            return DispatchOutcome.failure(ex.getMessage());
        }
    }
}
