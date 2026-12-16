package com.hotel.notification.consumer;

import tools.jackson.databind.ObjectMapper;
import com.hotel.notification.dto.NotificationEvent;
import com.hotel.notification.service.NotificationService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class NotificationWorker {
    private final NotificationQueue queue;
    private final NotificationService notifications;
    private final ObjectMapper json;

    public NotificationWorker(NotificationQueue queue, NotificationService notifications, ObjectMapper json) {
        this.queue = queue;
        this.notifications = notifications;
        this.json = json;
    }

    @Scheduled(fixedDelay = 2000)
    public void consume() {
        for (var message : queue.receive()) {
            try {
                if (notifications.deliver(json.readValue(message.body(), NotificationEvent.class))) {
                    queue.acknowledge(message);
                }
            } catch (Exception e) {
                // Keep failed messages in SQS for visibility timeout and DLQ retries.
            }
        }
    }
}
