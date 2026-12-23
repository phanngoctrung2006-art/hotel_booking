package com.hotel.booking.outbox;

import lombok.extern.slf4j.Slf4j;
import com.hotel.booking.repository.BookingOutboxRepository;
import com.hotel.common.client.NotificationClient;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;

@Component
@ConditionalOnProperty(name = "stayviet.maintenance.enabled", havingValue = "true", matchIfMissing = true)
@Slf4j
public class BookingOutboxPublisher {
    private final BookingOutboxRepository bookingOutboxRepository;
    private final NotificationClient notifications;

    public BookingOutboxPublisher(BookingOutboxRepository bookingOutboxRepository, NotificationClient notifications) {
        this.bookingOutboxRepository = bookingOutboxRepository;
        this.notifications = notifications;
    }

    @Scheduled(fixedDelay = 5000)
    public void publish() {
        for (var event : bookingOutboxRepository.findPendingEvents()) {
            try {
                notifications.publish(event.getPayload());
                bookingOutboxRepository.markEventSent(event.getEventId());
                log.info("Outbox event published bookingId={} eventId={} type={}", event.getBookingId(), event.getEventId(), event.getType());
            } catch (RestClientException e) {
                log.warn("Outbox publish deferred bookingId={} eventId={} error={}", event.getBookingId(), event.getEventId(), e.getClass().getSimpleName());
                return;
            }
        }
    }
}
