package com.hotel.room.service;

import lombok.extern.slf4j.Slf4j;
import com.hotel.room.entity.Room;
import com.hotel.room.entity.RoomType;
import com.hotel.room.repository.RoomTypeRepository;
import lombok.RequiredArgsConstructor;
import com.hotel.common.enums.ErrorMessage;

import com.hotel.common.ApiError;
import com.hotel.common.Identity;
import java.time.*;
import java.util.*;
import org.springframework.transaction.annotation.Transactional;
import com.hotel.room.dto.*;
import com.hotel.room.repository.RoomRepository;
import com.hotel.room.repository.RoomPricingRepository;
import com.hotel.common.Identity.Actor;
import org.springframework.stereotype.Service;
import com.hotel.room.security.RoomAccessPolicy;
import com.hotel.room.entity.RoomPrice;

@Service
@RequiredArgsConstructor
@Slf4j
public class RoomManagementService {
    private final RoomAccessPolicy roomAccessPolicy;
    private final RoomRepository repository;
    private final RoomPricingRepository roomPricingRepository;

    private final RoomTypeRepository roomTypes;

    @Transactional
    public void createType(Actor actor, long hotelId, RoomTypeRequest input) {
        roomAccessPolicy.manage(actor,hotelId); roomAccessPolicy.lockHotel(hotelId);
        if (input.name()==null||input.name().isBlank()||input.capacity()<1||input.basePrice()==null||input.basePrice().signum()<0) throw ApiError.invalid(ErrorMessage.INVALID_ROOM_TYPE);
        roomTypes.save(new RoomType(hotelId, input.name(), input.capacity(), input.basePrice()));
        CommitLog.afterCommit(() -> log.info("Room type created actorId={} hotelId={}", actor.id(), hotelId));
    }

    @Transactional
    public void addRoom(Actor actor, long hotelId, long typeId, PhysicalRoomRequest input) {
        roomAccessPolicy.manage(actor,hotelId); roomAccessPolicy.lockHotel(hotelId);
        if(input.number()==null||input.number().isBlank()) throw ApiError.invalid(ErrorMessage.ROOM_NUMBER_REQUIRED);
        if(!roomTypes.existsByIdAndHotelId(typeId, hotelId)) throw ApiError.missing();
        if(repository.existsRoomNumber(hotelId, input.number()))
            throw new ApiError(409, ErrorMessage.ROOM_NUMBER_EXISTS);
        repository.save(new Room(typeId, input.number(), !Boolean.FALSE.equals(input.active())));
        CommitLog.afterCommit(() -> log.info("Room created actorId={} hotelId={} roomTypeId={}", actor.id(), hotelId, typeId));
    }

    @Transactional
    public void updateRoom(Actor actor, long hotelId, long roomId, PhysicalRoomRequest input) {
        roomAccessPolicy.manage(actor,hotelId); roomAccessPolicy.lockHotel(hotelId); roomAccessPolicy.ownedRoom(hotelId,roomId);
        if(input.active()==null) throw ApiError.invalid(ErrorMessage.ROOM_STATUS_REQUIRED);
        repository.findById(roomId).orElseThrow(ApiError::missing).changeAvailability(input.active());
        CommitLog.afterCommit(() -> log.info("Room availability updated actorId={} hotelId={} roomId={} active={}", actor.id(), hotelId, roomId, input.active()));
    }

    @Transactional
    public void price(Actor actor, long hotelId, long roomId, DailyPriceRequest input) {
        roomAccessPolicy.manage(actor,hotelId); roomAccessPolicy.lockHotel(hotelId); roomAccessPolicy.ownedRoom(hotelId,roomId);
        if(input.date()==null||input.amount()==null||input.amount().signum()<0) throw ApiError.invalid(ErrorMessage.INVALID_DAILY_PRICE);
        roomPricingRepository.save(new RoomPrice(roomId, input.date(), input.amount()));
        CommitLog.afterCommit(() -> log.info("Room price updated actorId={} hotelId={} roomId={} date={}", actor.id(), hotelId, roomId, input.date()));
    }
}
