package com.zero.notification.application.service.dispatch;

import com.zero.notification.domain.model.Notification;
import com.zero.notification.domain.model.NotificationChannel;

public interface NotificationChannelAdapter {

    NotificationChannel channel();

    void send(Notification notification);
}
