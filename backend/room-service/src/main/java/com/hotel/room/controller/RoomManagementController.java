package com.hotel.room.controller;

import com.hotel.room.dto.*;
import com.hotel.room.service.RoomManagementService;
import com.hotel.common.Identity.Actor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;

@RestController
public class RoomManagementController {
    private final RoomManagementService roomManagementService;

    public RoomManagementController(RoomManagementService roomManagementService) {
        this.roomManagementService = roomManagementService;
    }

    @PostMapping("/api/rooms/admin/hotels/{hotelId}/types")
    public void createType(@AuthenticationPrincipal Actor actor,
            @PathVariable long hotelId,
            @Valid @RequestBody RoomTypeRequest input) {
        roomManagementService.createType(actor, hotelId, input);
    }

    @PostMapping("/api/rooms/admin/hotels/{hotelId}/types/{typeId}/rooms")
    public void addRoom(@AuthenticationPrincipal Actor actor,
            @PathVariable long hotelId,
            @PathVariable long typeId,
            @Valid @RequestBody PhysicalRoomRequest input) {
        roomManagementService.addRoom(actor, hotelId, typeId, input);
    }

    @PatchMapping("/api/rooms/admin/hotels/{hotelId}/rooms/{roomId}")
    public void updateRoom(@AuthenticationPrincipal Actor actor,
            @PathVariable long hotelId,
            @PathVariable long roomId,
            @Valid @RequestBody PhysicalRoomRequest input) {
        roomManagementService.updateRoom(actor, hotelId, roomId, input);
    }

    @PutMapping("/api/rooms/admin/hotels/{hotelId}/rooms/{roomId}/price")
    public void price(@AuthenticationPrincipal Actor actor,
            @PathVariable long hotelId,
            @PathVariable long roomId,
            @Valid @RequestBody DailyPriceRequest input) {
        roomManagementService.price(actor, hotelId, roomId, input);
    }
}
