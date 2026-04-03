package com.zero.notification.application.api;

import com.zero.notification.application.api.dto.NotificationResponse;
import com.zero.notification.application.api.dto.ScheduleNotificationRequest;
import com.zero.notification.application.service.NotificationService;
import com.zero.notification.domain.model.Notification;
import com.zero.notification.domain.model.NotificationStatus;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @PostMapping
    public ResponseEntity<NotificationResponse> schedule(@Valid @RequestBody ScheduleNotificationRequest request) {
        Notification notification = notificationService.scheduleNotification(request.toCommand());
        return ResponseEntity.status(HttpStatus.CREATED).body(NotificationResponse.from(notification));
    }

    @PostMapping("/{notificationId}/delivered")
    public NotificationResponse markDelivered(@PathVariable UUID notificationId) {
        Notification notification = notificationService.markDelivered(notificationId, Instant.now());
        return NotificationResponse.from(notification);
    }

    @PostMapping("/{notificationId}/failed")
    public NotificationResponse markFailed(@PathVariable UUID notificationId,
                                           @RequestParam String reason) {
        Notification notification = notificationService.markFailed(notificationId, reason, Instant.now());
        return NotificationResponse.from(notification);
    }

    @GetMapping("/{notificationId}")
    public NotificationResponse getNotification(@PathVariable UUID notificationId) {
        return NotificationResponse.from(notificationService.getNotification(notificationId));
    }

    @GetMapping
    public List<NotificationResponse> list(@RequestParam(name = "status", defaultValue = "PENDING") NotificationStatus status) {
        return notificationService.listByStatus(status).stream()
                .map(NotificationResponse::from)
                .toList();
    }
}
