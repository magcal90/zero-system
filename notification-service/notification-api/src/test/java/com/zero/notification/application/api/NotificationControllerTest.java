package com.zero.notification.application.api;

import tools.jackson.databind.ObjectMapper;
import com.zero.notification.application.api.dto.ScheduleNotificationRequest;
import com.zero.notification.application.service.NotificationService;
import com.zero.notification.domain.model.Notification;
import com.zero.notification.domain.model.NotificationChannel;
import com.zero.notification.domain.model.NotificationStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class NotificationControllerTest {

    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = JsonMapper.builder().findAndAddModules().build();

    @Mock
    private NotificationService notificationService;

    @BeforeEach
    void setUp() {
        NotificationController controller = new NotificationController(notificationService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void schedulesNotification() throws Exception {
        Notification notification = Notification.schedule(UUID.randomUUID(), NotificationChannel.EMAIL, "user@example.com", "Hello", Instant.now());
        when(notificationService.scheduleNotification(any())).thenReturn(notification);

        ScheduleNotificationRequest request = new ScheduleNotificationRequest(notification.workflowId(), NotificationChannel.EMAIL, "user@example.com", "Hello", Instant.now());

        mockMvc.perform(post("/api/v1/notifications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.channel").value(NotificationChannel.EMAIL.name()));
    }

    @Test
    void listsNotifications() throws Exception {
        Notification notification = Notification.schedule(UUID.randomUUID(), NotificationChannel.EMAIL, "user@example.com", "Hello", Instant.now());
        when(notificationService.listByStatus(any())).thenReturn(List.of(notification));

        mockMvc.perform(get("/api/v1/notifications")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value(NotificationStatus.PENDING.name()));
    }
}
