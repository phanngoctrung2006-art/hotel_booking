package com.hotel.room.repository;

import com.hotel.room.entity.Allocation;
import com.hotel.room.entity.RoomCandidate;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.jpa.repository.Query;

public interface RoomAllocationRepository extends JpaRepository<Allocation, Long> {
    // A release can arrive before the first hold. Both first writers must serialize on
    // the booking key, even when no row or hotel to lock exists yet.
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @NativeQuery("INSERT IGNORE INTO allocations(booking_id,hotel_id,state) VALUES(?1,?2,'OPEN')")
    int openAllocation(long bookingId, long hotelId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @NativeQuery("INSERT INTO allocations(booking_id,state) VALUES(?1,'RELEASED') ON DUPLICATE KEY UPDATE state='RELEASED'")
    int markReleased(long bookingId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Allocation a where a.bookingId = ?1")
    Optional<Allocation> lockAllocation(long bookingId);

    @Query("select a.hotelId from Allocation a where a.bookingId = ?1")
    Long findAllocationHotel(long bookingId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Allocation a set a.state = EXPIRED where a.bookingId = ?1")
    int expireAllocation(long bookingId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update Allocation a set a.state = HELD, a.expiresAt = ?1, a.result = ?2, a.payloadHash = ?3
            where a.bookingId = ?4
            """)
    int saveHold(Instant expiresAt, String result, String hash, long bookingId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Allocation a set a.state = BOOKED where a.bookingId = ?1 and a.state = HELD and a.expiresAt > ?2")
    int confirmAllocation(long bookingId, Instant now);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from RoomNight i where i.bookingId = ?1")
    int releaseNights(long bookingId);

    @Query("""
            select count(n) from RoomNight n where n.bookingId = ?1 and n.roomId = ?2
            and n.stayDate >= ?3 and n.stayDate < ?4
            """)
    long countOwnedNights(long bookingId, long roomId, LocalDate checkIn, LocalDate checkOut);

    @Query("select c.result from AllocationChange c where c.bookingId = ?1 and c.changeId = ?2")
    Optional<String> findAppliedChange(long bookingId, String changeId);

    @Query("""
            select count(i) from RoomNight i where i.roomId = ?1 and i.stayDate >= ?2
            and i.stayDate < ?3 and i.bookingId <> ?4
            """)
    long countConflictingNights(long roomId, LocalDate checkIn, LocalDate checkOut, long bookingId);

    @Query("""
            select coalesce(sum(p.price), 0BD) + (?4 - count(p.price)) * t.basePrice
            from Room r join RoomType t on t.id = r.roomTypeId
            left join RoomPrice p on p.roomId = r.id and p.priceDate >= ?2 and p.priceDate < ?3
            where r.id = ?1 group by t.basePrice
            """)
    BigDecimal calculatePrice(long roomId, LocalDate checkIn, LocalDate checkOut, long nights);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Allocation a set a.result = ?1 where a.bookingId = ?2")
    int saveAllocationResult(String result, long bookingId);

    @Query("select distinct a.hotelId from Allocation a where a.state = HELD and a.expiresAt <= ?1 order by a.hotelId")
    List<Long> findHotelsWithExpiredHolds(Instant now);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Allocation a set a.state = EXPIRED where a.hotelId = ?1 and a.state = HELD and a.expiresAt <= ?2")
    int expireHotelAllocations(long hotelId, Instant now);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            delete from RoomNight i where i.bookingId in
                (select a.bookingId from Allocation a where a.hotelId = ?1 and a.state = EXPIRED)
            """)
    int removeExpiredNights(long hotelId);

    @Query("""
            select new com.hotel.room.entity.RoomCandidate(r.id, r.number,
                coalesce(sum(p.price), 0BD) + (?4 - count(p.price)) * t.basePrice)
            from Room r join RoomType t on t.id = r.roomTypeId
            left join RoomPrice p on p.roomId = r.id and p.priceDate >= ?2 and p.priceDate < ?3
            where r.roomTypeId = ?1 and r.active = true and not exists (
                select 1 from RoomNight i join Allocation a on a.bookingId = i.bookingId
                where i.roomId = r.id and i.stayDate >= ?2 and i.stayDate < ?3
                and (a.state = BOOKED or (a.state = HELD and a.expiresAt > ?5)))
            group by r.id, r.number, t.basePrice
            order by coalesce(sum(p.price), 0BD) + (?4 - count(p.price)) * t.basePrice, r.id
            """)
    List<RoomCandidate> findAvailableRooms(long typeId, LocalDate checkIn, LocalDate checkOut, long nights, Instant now);
}
