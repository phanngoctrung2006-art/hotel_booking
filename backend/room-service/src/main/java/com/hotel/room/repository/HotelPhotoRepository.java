package com.hotel.room.repository;

import com.hotel.common.StoredImage;
import com.hotel.room.entity.HotelPhoto;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Pageable;

public interface HotelPhotoRepository extends JpaRepository<HotelPhoto, String> {
    @Transactional
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from HotelPhoto p where p.hotelId = ?1 and p.id = ?2")
    int deletePhoto(long hotelId, String id);

    @Query("select new com.hotel.common.StoredImage(p.mime, p.content) from HotelPhoto p where p.id = ?1")
    List<StoredImage> findPhoto(String id);

    @Query("""
            select p.id from HotelPhoto p where p.hotelId = ?1
            and (p.roomId = ?2 or (p.roomId is null and ?2 is null)) order by p.uploadedAt desc, p.id
            """)
    List<String> findPhotoIds(long hotelId, Long roomId);

    @Query("""
            select p.id from HotelPhoto p join Room r on p.roomId = r.id
            where r.roomTypeId = ?1 and r.active = true order by p.uploadedAt desc, p.id
            """)
    List<String> findFirstRoomPhoto(long roomTypeId, Pageable limit);
}
