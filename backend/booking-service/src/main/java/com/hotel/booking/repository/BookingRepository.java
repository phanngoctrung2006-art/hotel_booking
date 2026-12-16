package com.hotel.booking.repository;

import com.hotel.booking.entity.BookingRecord;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.domain.Pageable;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import com.hotel.booking.enums.BookingStatus;

public interface BookingRepository extends JpaRepository<BookingRecord, Long> {

    // The MySQL clock anchors the retry window used across services.
    @NativeQuery("SELECT UTC_TIMESTAMP(6) + INTERVAL 30 MINUTE")
    Timestamp nextDeadline();

    Optional<BookingRecord> findByUserIdAndIdempotencyKey(long userId, String key);

    String VISIBLE = " from BookingRecord b where (?1 is null or b.status = ?1) "
        + "and (?2 is null or b.userId = ?2) and (?3 is null or b.hotelId = ?3)";

    @Query("select count(b)" + VISIBLE)
    long countBookings(BookingStatus status, Long userId, Long hotelId);

    @Query("select b" + VISIBLE + " order by b.id desc")
    List<BookingRecord> listBookings(BookingStatus status, Long userId, Long hotelId, Pageable page);

    // Hibernate instant uses the UTC MySQL session clock within the conditional update.
    @Transactional
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
        update BookingRecord b set b.status = CANCEL_PENDING
        where b.id = ?1 and b.status = CONFIRMED and b.cancelDeadline >= instant
        """)
    int requestCancellation(long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from BookingRecord b where b.id = ?1")
    BookingRecord lockBooking(long id);

    @Transactional
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update BookingRecord set status=CHECKED_IN WHERE id=?1 AND status=CONFIRMED")
    int markCheckedIn(long id);

    @Transactional
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update BookingRecord b set b.status = COMPLETED, b.completedAt = instant where b.id = ?1 and b.status = CHECKED_IN")
    int markCompleted(long id);

    @Transactional
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update BookingRecord b set b.status = COMPLETED, b.completedAt = ?2 where b.id = ?1 and b.status = CHECKED_IN")
    int markCompletedAt(long id, Instant completedAt);

    @Query("""
        select b.id from BookingRecord b
        where b.status = CHECKED_IN and b.checkOut <= ?1 and b.id > ?2
          and exists (select 1 from StayRecord s where s.bookingId = b.id
            and s.actualCheckIn is not null and s.actualCheckOut is not null)
          and not exists (select 1 from StayRecord s where s.bookingId = b.id
            and s.actualCheckIn is not null and s.actualCheckOut is null)
        order by b.id
        """)
    List<Long> findStayCompletionCandidates(LocalDate latestCheckout, long afterId, Pageable page);

    @Transactional
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
        update BookingRecord b set b.status = CHANGE_PENDING, b.changeRequest = ?1, b.failure = null
        where b.id = ?2 and b.status = CONFIRMED and b.checkInAt > instant
        """)
    int requestChange(String request, long id);

    @Query("select b.id from BookingRecord b where (b.status in (PENDING, APPROVAL_PENDING, RELEASE_PENDING, CANCEL_PENDING, CHANGE_PENDING) or (b.status = AWAITING_APPROVAL and b.deadline <= instant)) order by b.id")
    List<Long> findPendingIds(Pageable page);

    @Transactional
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    // The changeId predicate is a MySQL JSON compare-and-set against stale retries.
    @NativeQuery("""
                    UPDATE bookings SET status='CONFIRMED',allocation=?1,check_in=?2,check_out=?3,check_in_at=?4,cancel_deadline=?5,change_request=NULL
                    WHERE id=?6 AND status='CHANGE_PENDING' AND JSON_UNQUOTE(JSON_EXTRACT(change_request,'$.changeId'))=?7
                    """)
    int commitChange(String allocation, Object checkIn, Object checkOut, Timestamp checkInAt, Timestamp cancelDeadline, long id, Object changeId);

    @Transactional
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update BookingRecord set status=EXPIRED WHERE id=?1 AND status=RELEASE_PENDING")
    int expireReleased(long id);

    @Transactional
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update BookingRecord set status=RELEASE_PENDING WHERE id=?1 AND status=?2")
    int requestRelease(long id, BookingStatus previous);

    @Transactional
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update BookingRecord b set b.status = RELEASE_PENDING, b.failure = ?2 where b.id = ?1 and b.status = PENDING")
    int requestReleaseAfterFailure(long id, String failure);

    @Transactional
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
        update BookingRecord b set b.allocation = ?1, b.status = AWAITING_APPROVAL
        where b.id = ?2 and b.status = PENDING and b.deadline > instant
        """)
    int awaitApproval(String allocation, long id);

    @Transactional
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
        update BookingRecord b set b.status = APPROVAL_PENDING
        where b.id = ?1 and b.status = AWAITING_APPROVAL and b.deadline > instant
        """)
    int requestApproval(long id);

    @Transactional
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update BookingRecord set status=EXPIRED WHERE id=?1 AND status=PENDING")
    int expirePending(long id);

    @Transactional
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @NativeQuery("""
                        UPDATE bookings SET status='CONFIRMED',failure=?1,change_request=NULL WHERE id=?2 AND status='CHANGE_PENDING'
                         AND JSON_UNQUOTE(JSON_EXTRACT(change_request,'$.changeId'))=?3
                        """)
    int rejectChange(String error, long id, Object changeId);

    @Transactional
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update BookingRecord b set b.status = FAILED, b.failure = ?1 where b.id = ?2 and b.status = ?3")
    int failBooking(String error, long id, BookingStatus previous);

    @Transactional
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
        update BookingRecord b set b.status = ?1, b.allocation = ?2, b.checkInAt = ?3, b.cancelDeadline = ?4
        where b.id = ?5 and b.status = ?6
        """)
    int confirmBooking(BookingStatus status, String allocation, Instant checkInAt, Instant cancelDeadline, long id, BookingStatus previous);

    @Transactional
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update BookingRecord b set b.status = ?1, b.cancelledAt = instant where b.id = ?2 and b.status = ?3")
    int finishCancellation(BookingStatus status, long id, BookingStatus previous);
}
