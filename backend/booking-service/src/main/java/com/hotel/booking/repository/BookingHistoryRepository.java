package com.hotel.booking.repository;

import com.hotel.booking.entity.BookingHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface BookingHistoryRepository extends JpaRepository<BookingHistory, Long> {
    List<BookingHistory> findByBookingIdOrderByIdAsc(long bookingId);
}
