package com.hotel.booking.outbox;

import com.hotel.booking.repository.BookingOutboxRepository;
import com.hotel.common.client.NotificationClient;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;

@Component
@ConditionalOnProperty(name = "stayviet.maintenance.enabled", havingValue = "true", matchIfMissing = true)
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
            } catch (RestClientException e) {
                return;
            }
        }
    }
}
