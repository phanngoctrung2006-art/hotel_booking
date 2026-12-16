package com.hotel.booking.repository;

import com.hotel.booking.entity.GuestDocument;
import com.hotel.common.StoredImage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;
import java.util.Optional;

public interface GuestDocumentRepository extends JpaRepository<GuestDocument, String> {

    @Transactional
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update GuestDocument d set d.bookingId = ?1 where d.id = ?2 and d.userId = ?3 and d.bookingId is null")
    int attachDocument(long bookingId, String documentId, long userId);

    @Query("""
        select new com.hotel.common.StoredImage(d.mime, d.content) from GuestDocument d
        where d.id = ?1 and (d.userId = ?2 or (?3 = true and exists (
            select 1 from BookingRecord b where b.id = d.bookingId and b.hotelId = ?4
        )))
        """)
    Optional<StoredImage> findAccessibleDocument(String id, long userId, boolean staff, long hotelId);

    // MySQL multi-table deletion uses the database clock and the local no-show date in one statement.
    @Transactional
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @NativeQuery("""
            DELETE d FROM documents d LEFT JOIN bookings b ON b.id=d.booking_id
            WHERE (d.booking_id IS NULL AND d.created_at<UTC_TIMESTAMP(6)-INTERVAL 1 DAY)
             OR (b.status='CANCELLED' AND b.cancelled_at<=UTC_TIMESTAMP(6)-INTERVAL 30 DAY)
             OR (b.status='COMPLETED' AND b.completed_at<=UTC_TIMESTAMP(6)-INTERVAL 30 DAY)
             OR (b.status='CONFIRMED' AND b.check_out<=DATE(CONVERT_TZ(UTC_TIMESTAMP(),'+00:00','+07:00'))-INTERVAL 30 DAY)
             OR (b.status IN ('FAILED','EXPIRED') AND b.deadline<UTC_TIMESTAMP(6)-INTERVAL 1 DAY)
            """)
    int deleteExpiredDocuments();

    @Transactional
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update GuestDocument d set d.bookingId = null where d.bookingId = ?1")
    int detachDocuments(long id);
}
