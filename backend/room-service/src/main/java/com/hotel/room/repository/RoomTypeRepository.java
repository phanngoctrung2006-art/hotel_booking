package com.hotel.room.repository;

import com.hotel.room.entity.RoomType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoomTypeRepository extends JpaRepository<RoomType, Long> {
    List<RoomType> findByHotelIdAndCapacityGreaterThanEqualOrderById(long hotelId, int capacity);
    List<RoomType> findByHotelIdOrderById(long hotelId);
    Optional<RoomType> findByIdAndHotelId(long id, long hotelId);
    boolean existsByIdAndHotelId(long id, long hotelId);
}
