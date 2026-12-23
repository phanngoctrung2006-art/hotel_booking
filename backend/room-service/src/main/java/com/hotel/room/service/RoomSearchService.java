package com.hotel.room.service;

import lombok.extern.slf4j.Slf4j;
import com.hotel.common.dto.PageResponse;
import com.hotel.common.enums.ErrorMessage;

import com.hotel.common.ApiError;
import com.hotel.common.Identity;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import com.hotel.room.dto.*;
import com.hotel.room.repository.RoomTypeRepository;
import lombok.RequiredArgsConstructor;
import com.hotel.room.repository.HotelRepository;
import com.hotel.room.repository.RoomAllocationRepository;
import com.hotel.room.repository.HotelPhotoRepository;
import org.springframework.stereotype.Service;
import com.hotel.room.entity.RoomCandidate;
import com.hotel.room.entity.Stay;
import java.time.temporal.ChronoUnit;
import org.springframework.data.domain.PageRequest;

@Service
@RequiredArgsConstructor
@Slf4j
public class RoomSearchService {
    private final RoomTypeRepository roomTypes;
    private final HotelRepository hotelRepository;
    private final RoomAllocationRepository roomAllocationRepository;
    private final HotelPhotoRepository photos;

    public List<String> destinations() {
        return hotelRepository.listCities();
    }

    public List<String> amenities() {
        return hotelRepository.listAmenityLabels();
    }

    public PageResponse<HotelResponse> search(String city, LocalDate checkIn, LocalDate checkOut, Long hotelId, int page, int size, int guests, String amenity, BigDecimal minPrice, BigDecimal maxPrice) {
        var stay = new Stay(checkIn, checkOut);
        if (page < 0 || page > 10000 || size < 1 || size > 50) throw ApiError.invalid(ErrorMessage.INVALID_PAGINATION);
        if (guests < 1 || guests > 12 || amenity.length() > 80 || (minPrice != null && minPrice.signum() < 0)
            || (maxPrice != null && maxPrice.signum() < 0) || (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0))
            throw ApiError.invalid(ErrorMessage.INVALID_ROOM_SEARCH_FILTER);
        var hotels = hotelRepository.findHotelsByCity(city, hotelId, amenity);
        var available = new ArrayList<HotelResponse>();
        for (var hotel : hotels) {
            var shown = new ArrayList<RoomTypeResponse>();
            for (var type : roomTypes.findByHotelIdAndCapacityGreaterThanEqualOrderById(hotel.getId(), guests)) {
                var matches = candidates(type.getId(), stay).stream().filter(room -> {
                    var price = room.total();
                    return (minPrice == null || price.compareTo(minPrice) >= 0)
                        && (maxPrice == null || price.compareTo(maxPrice) <= 0);
                }).toList();
                if (!matches.isEmpty()) {
                    shown.add(new RoomTypeResponse(type.getId(), type.getName(), type.getCapacity(),
                        matches.size(), matches.get(0).total(), hotelId == null ? null : firstRoomPhoto(type.getId()),
                        null, null, null));
                }
            }
            if (shown.isEmpty()) continue;
            var images = photos.findPhotoIds(hotel.getId(), null).stream()
                .map(id -> "/api/rooms/photos/" + id).toList();
            available.add(new HotelResponse(hotel.getId(), hotel.getName(), hotel.getCity(), hotel.getAddress(),
                hotel.getDescription(), images.isEmpty() ? hotel.getImageUrl() : images.get(0), hotel.getTimeZone(),
                null, hotelId == null ? null : images, hotelId == null ? null : hotelRepository.findHotelAmenities(hotelId), shown));
        }
        log.info("Room search completed hotelId={} checkIn={} checkOut={} guests={} availableHotels={}", hotelId, checkIn, checkOut, guests, available.size());
        int from = Math.min(page * size, available.size());
        return new PageResponse<>(available.subList(from, Math.min(from + size, available.size())), available.size());
    }

    List<RoomCandidate> candidates(long type, Stay stay) {
        return roomAllocationRepository.findAvailableRooms(type, stay.checkIn(), stay.checkOut(),
            ChronoUnit.DAYS.between(stay.checkIn(), stay.checkOut()), Instant.now());
    }

    String firstRoomPhoto(long roomTypeId) {
        var ids=photos.findFirstRoomPhoto(roomTypeId, PageRequest.of(0, 1));
        return ids.isEmpty()?null:"/api/rooms/photos/"+ids.get(0);
    }
}
