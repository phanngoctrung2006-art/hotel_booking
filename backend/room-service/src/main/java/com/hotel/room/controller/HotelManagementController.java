package com.hotel.room.controller;

import com.hotel.room.dto.*;
import com.hotel.room.service.HotelManagementService;
import com.hotel.common.Identity.Actor;
import java.util.List;
import java.util.Map;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;

@RestController
public class HotelManagementController {
    private final HotelManagementService hotelManagementService;

    public HotelManagementController(HotelManagementService hotelManagementService) {
        this.hotelManagementService = hotelManagementService;
    }

    @PostMapping("/api/rooms/admin/hotels")
    public void createHotel(@AuthenticationPrincipal Actor actor,
            @Valid @RequestBody HotelRequest input) {
        hotelManagementService.createHotel(actor, input);
    }

    @GetMapping("/api/rooms/admin/hotels")
    public List<HotelResponse> managed(@AuthenticationPrincipal Actor actor) {
        return hotelManagementService.managed(actor);
    }

    @PutMapping("/api/rooms/admin/hotels/{hotelId}")
    public void updateHotel(@AuthenticationPrincipal Actor actor,
            @PathVariable long hotelId,
            @Valid @RequestBody HotelRequest input) {
        hotelManagementService.updateHotel(actor, hotelId, input);
    }
}
