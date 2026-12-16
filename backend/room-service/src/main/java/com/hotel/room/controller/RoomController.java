package com.hotel.room.controller;

import com.hotel.common.dto.PageResponse;
import com.hotel.room.dto.*;
import com.hotel.room.service.RoomSearchService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
public class RoomController {
    private final RoomSearchService roomSearchService;

    public RoomController(RoomSearchService roomSearchService) {
        this.roomSearchService = roomSearchService;
    }

    @GetMapping("/api/rooms/destinations")
    public List<String> destinations() {
        return roomSearchService.destinations();
    }

    @GetMapping("/api/rooms/amenities")
    public List<String> amenities() {
        return roomSearchService.amenities();
    }

    @GetMapping("/api/rooms")
    public PageResponse<HotelResponse> search(@RequestParam String city,
            @RequestParam LocalDate checkIn,
            @RequestParam LocalDate checkOut,
            @RequestParam(required = false) Long hotelId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size,
            @RequestParam(defaultValue = "1") int guests,
            @RequestParam(defaultValue = "") String amenity,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice) {
        return roomSearchService.search(city, checkIn, checkOut, hotelId, page, size, guests, amenity, minPrice, maxPrice);
    }
}
