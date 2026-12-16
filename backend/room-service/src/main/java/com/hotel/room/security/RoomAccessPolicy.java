package com.hotel.room.security;


import com.hotel.common.enums.UserRole;
import com.hotel.common.ApiError;
import com.hotel.common.Identity;
import java.time.*;
import java.util.*;
import com.hotel.room.dto.*;
import com.hotel.room.repository.RoomRepository;
import com.hotel.room.entity.Hotel;
import com.hotel.room.repository.HotelRepository;
import com.hotel.common.Identity.Actor;
import org.springframework.stereotype.Service;

@Service
public class RoomAccessPolicy {
    private final RoomRepository repository;
    private final HotelRepository hotelRepository;

    public RoomAccessPolicy(RoomRepository repository, HotelRepository hotelRepository) {
        this.repository = repository;
        this.hotelRepository = hotelRepository;
    }

    public void manage(Actor actor,long hotelId) {

        if (UserRole.ADMIN.equals(actor.role())) return;
        actor.require(UserRole.STAFF);
        if (actor.hotelId()!=hotelId) throw ApiError.missing();
    }

    public void ownedRoom(long hotelId,long room) {
        if(!repository.existsHotelRoom(room, hotelId)) throw ApiError.missing();
    }

    public Hotel lockHotel(long id) {
        return hotelRepository.lockHotel(id).orElseThrow(ApiError::missing);
    }
}
