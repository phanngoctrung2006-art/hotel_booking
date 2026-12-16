package com.hotel.room.repository;

import com.hotel.room.entity.Hotel;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface HotelRepository extends JpaRepository<Hotel, Long> {
    @Query("select distinct h.city from Hotel h order by h.city")
    List<String> listCities();

    @Query("select distinct label from Hotel h join h.amenities label order by label")
    List<String> listAmenityLabels();

    @Query("""
            select h from Hotel h where h.city = ?1 and (?2 is null or h.id = ?2)
            and (?3 = '' or ?3 member of h.amenities) order by h.id
            """)
    List<Hotel> findHotelsByCity(String city, Long hotelId, String amenity);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select h from Hotel h where h.id = ?1")
    Optional<Hotel> lockHotel(long hotelId);

    List<Hotel> findAllByOrderByIdAsc();
    List<Hotel> findAllById(long id);

    @Query("select label from Hotel h join h.amenities label where h.id = ?1 order by label")
    List<String> findHotelAmenities(long hotelId);
}
