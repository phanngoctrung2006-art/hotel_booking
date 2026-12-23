package com.hotel.room.service;

import lombok.extern.slf4j.Slf4j;
import com.hotel.common.ApiError;
import com.hotel.common.Identity.Actor;
import com.hotel.common.enums.ErrorMessage;
import com.hotel.common.enums.UserRole;
import com.hotel.room.dto.*;
import com.hotel.room.entity.Hotel;
import com.hotel.room.mapper.HotelMapper;
import com.hotel.room.repository.HotelRepository;
import com.hotel.room.repository.HotelPhotoRepository;
import com.hotel.room.repository.RoomRepository;
import com.hotel.room.repository.RoomTypeRepository;
import com.hotel.room.security.RoomAccessPolicy;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class HotelManagementService {
    private final HotelPhotoRepository photos;
    private final RoomAccessPolicy roomAccessPolicy;
    private final RoomRepository repository;
    private final RoomTypeRepository roomTypes;
    private final HotelRepository hotelRepository;
    private final HotelMapper hotelMapper;

    @Transactional
    public void createHotel(Actor actor, HotelRequest input) {
        actor.require(UserRole.ADMIN);
        validate(input);
        var hotel = hotelMapper.toEntity(input);
        replaceAmenities(hotel, input.amenities());
        hotelRepository.save(hotel);
        CommitLog.afterCommit(() -> log.info("Hotel created actorId={} hotelId={}", actor.id(), hotel.getId()));
    }

    @Transactional(readOnly = true)
    public List<HotelResponse> managed(Actor actor) {
        if (!Set.of(UserRole.ADMIN, UserRole.STAFF).contains(actor.role())) actor.require(UserRole.STAFF);
        var hotels = actor.role() == UserRole.ADMIN ? hotelRepository.findAllByOrderByIdAsc()
            : hotelRepository.findAllById(actor.hotelId());
        return hotels.stream().map(this::managedHotel).toList();
    }

    private HotelResponse managedHotel(Hotel hotel) {
        long id = hotel.getId();
        var types = roomTypes.findByHotelIdOrderById(id).stream().map(type -> {
            var rooms = repository.findByRoomTypeIdOrderById(type.getId()).stream()
                .map(room -> new RoomResponse(room.id(), room.roomTypeId(), room.number(), room.active(),
                    photos.findPhotoIds(id, room.id()))).toList();
            return new RoomTypeResponse(type.getId(), type.getName(), type.getCapacity(), null, null,
                null, id, type.getBasePrice(), rooms);
        }).toList();
        return new HotelResponse(id, hotel.getName(), hotel.getCity(), hotel.getAddress(), hotel.getDescription(),
            hotel.getImageUrl(), hotel.getTimeZone(), photos.findPhotoIds(id, null), null,
            hotelRepository.findHotelAmenities(id), types);
    }

    @Transactional
    public void updateHotel(Actor actor, long hotelId, HotelRequest input) {
        roomAccessPolicy.manage(actor, hotelId);
        var hotel = roomAccessPolicy.lockHotel(hotelId);
        validate(input);
        hotelMapper.update(input, hotel);
        replaceAmenities(hotel, input.amenities());
        CommitLog.afterCommit(() -> log.info("Hotel updated actorId={} hotelId={}", actor.id(), hotelId));
    }

    private static void validate(HotelRequest input) {
        if (input.name() == null || input.name().isBlank() || input.city() == null || input.city().isBlank())
            throw ApiError.invalid(ErrorMessage.HOTEL_NAME_AND_CITY_REQUIRED);
    }

    private static void replaceAmenities(Hotel hotel, String amenities) {
        if (amenities == null) return;
        var labels = Arrays.stream(amenities.split(",")).map(String::strip)
            .filter(label -> !label.isBlank()).distinct().toList();
        if (labels.size() > 20 || labels.stream().anyMatch(label -> label.length() > 80))
            throw ApiError.invalid(ErrorMessage.AMENITY_LIMIT_EXCEEDED);
        hotel.getAmenities().clear();
        hotel.getAmenities().addAll(labels);
    }
}
