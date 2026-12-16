package com.hotel.booking.entity;

import com.hotel.booking.enums.BookingStatus;
import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

@Entity
@Table(name = "bookings")
@Getter
@Accessors(fluent = true)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class BookingRecord {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;
    private long userId;
    private long hotelId;
    private String email;
    private String customerName;
    private String idempotencyKey;
    private String requestHash;
    @Enumerated(EnumType.STRING)
    private BookingStatus status;
    private String request;
    private String allocation;
    private String failure;
    private String changeRequest;
    private LocalDate checkIn;
    private LocalDate checkOut;
    private Instant checkInAt;
    private Instant cancelDeadline;
    private Instant deadline;
    private Instant completedAt;
    private Instant cancelledAt;

    public static BookingRecord pending(long userId, String email, String customerName, long hotelId, String key,
            String hash, String request, LocalDate checkIn, LocalDate checkOut, Instant deadline) {
        BookingRecord booking = new BookingRecord();
        booking.userId = userId;
        booking.email = email;
        booking.customerName = customerName;
        booking.hotelId = hotelId;
        booking.idempotencyKey = key;
        booking.requestHash = hash;
        booking.request = request;
        booking.status = BookingStatus.PENDING;
        booking.checkIn = checkIn;
        booking.checkOut = checkOut;
        booking.deadline = deadline;
        return booking;
    }
}
