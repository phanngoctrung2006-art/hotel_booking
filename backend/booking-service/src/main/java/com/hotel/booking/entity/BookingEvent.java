package com.hotel.booking.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import com.hotel.common.enums.NotificationEventType;

@Entity
@Table(name = "outbox")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class BookingEvent {
    @Id
    private String eventId;
    private long bookingId;
    private String type;
    private String payload;
    private boolean sent;

    public BookingEvent(String eventId, long bookingId, NotificationEventType type, String payload) {
        this.eventId = eventId;
        this.bookingId = bookingId;
        this.type = type.name();
        this.payload = payload;
    }
}
