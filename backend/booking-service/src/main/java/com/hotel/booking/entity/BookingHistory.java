package com.hotel.booking.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import com.hotel.booking.enums.BookingStatus;
import java.time.Instant;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.SourceType;

@Entity
@Table(name = "booking_history")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class BookingHistory {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private long bookingId;
    @Enumerated(EnumType.STRING)
    private BookingStatus previousStatus;
    @Enumerated(EnumType.STRING)
    private BookingStatus status;
    @CreationTimestamp(source = SourceType.DB)
    private Instant occurredAt;

    public BookingHistory(long bookingId, BookingStatus previousStatus, BookingStatus status) {
        this.bookingId = bookingId;
        this.previousStatus = previousStatus;
        this.status = status;
    }
}
