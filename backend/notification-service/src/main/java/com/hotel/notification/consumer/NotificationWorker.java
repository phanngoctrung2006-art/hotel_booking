package com.hotel.notification.consumer;

import lombok.extern.slf4j.Slf4j;
import tools.jackson.databind.ObjectMapper;
import com.hotel.notification.dto.NotificationEvent;
import com.hotel.notification.service.NotificationService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@Slf4j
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
                var event = json.readValue(message.body(), NotificationEvent.class);
                log.info("SQS message received bookingId={} eventId={} type={} messageId={}", event.bookingId(), event.eventId(), event.type(), message.messageId());
                if (notifications.deliver(event)) {
                    queue.acknowledge(message);
                    log.info("SQS message acknowledged bookingId={} eventId={} messageId={}", event.bookingId(), event.eventId(), message.messageId());
                }
            } catch (Exception e) {
                // Keep failed messages in SQS for visibility timeout and DLQ retries.
                log.warn("SQS processing deferred messageId={} error={}", message.messageId(), e.getClass().getSimpleName());
            }
        }
    }
}
