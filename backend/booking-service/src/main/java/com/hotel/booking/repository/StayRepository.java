package com.hotel.booking.repository;

import com.hotel.booking.entity.StayRecord;
import com.hotel.booking.entity.StayRecordId;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.repository.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

public interface StayRepository extends Repository<StayRecord, StayRecordId> {

    // Preserve the first check-in on retries, even under concurrent delivery.
    @Transactional
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @NativeQuery("INSERT IGNORE INTO stay_records(booking_id,room_id,actual_check_in) VALUES(?1,?2,UTC_TIMESTAMP(6))")
    int recordCheckIn(long bookingId, long roomId);

    @Transactional
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
        update StayRecord s set s.actualCheckOut = coalesce(s.actualCheckOut, instant)
        where s.bookingId = ?1 and s.roomId = ?2 and s.actualCheckIn is not null
        """)
    int recordCheckOut(long bookingId, long roomId);

    List<StayRecord> findByBookingIdOrderByRoomIdAsc(long bookingId);
}
