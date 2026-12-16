package com.hotel.room.repository;

import com.hotel.room.entity.Room;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface RoomRepository extends JpaRepository<Room, Long> {
    List<Room> findByRoomTypeIdOrderById(long typeId);
    boolean existsByIdAndActiveTrue(long id);

    @Query("""
            select count(r) > 0 from Room r join RoomType t on t.id = r.roomTypeId
            where t.hotelId = ?1 and r.number = ?2
            """)
    boolean existsRoomNumber(long hotelId, String number);

    @Query("""
            select count(r) > 0 from Room r join RoomType t on t.id = r.roomTypeId
            where r.id = ?1 and t.hotelId = ?2
            """)
    boolean existsHotelRoom(long roomId, long hotelId);
}
