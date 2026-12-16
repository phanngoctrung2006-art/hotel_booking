package com.hotel.booking.repository;

import com.hotel.booking.entity.BookingEvent;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import com.hotel.common.enums.NotificationEventType;

@Repository
@RequiredArgsConstructor
public class BookingOutboxRepository {
    private final EntityManager entityManager;

    @Transactional(readOnly = true)
    public List<BookingEvent> findPendingEvents() {
        return entityManager.createQuery(
                "select e from BookingEvent e where e.sent = false order by e.eventId", BookingEvent.class)
            .setMaxResults(25).getResultList();
    }

    @Transactional
    public void markEventSent(String eventId) {
        entityManager.createQuery("update BookingEvent e set e.sent = true where e.eventId = :id")
            .setParameter("id", eventId).executeUpdate();
    }

    @Transactional
    public void insertEvent(String eventId, long bookingId, NotificationEventType type, String payload) {
        // The same UUID is embedded in the notification payload. Never merge over an existing event.
        entityManager.persist(new BookingEvent(eventId, bookingId, type, payload));
    }
}
