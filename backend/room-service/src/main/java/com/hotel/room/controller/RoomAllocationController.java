package com.hotel.room.controller;

import com.hotel.common.dto.AllocationResponse;
import com.hotel.room.dto.*;
import com.hotel.room.service.RoomAllocationService;
import java.util.Map;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;

@RestController
public class RoomAllocationController {
    private final RoomAllocationService roomAllocationService;

    public RoomAllocationController(RoomAllocationService roomAllocationService) {
        this.roomAllocationService = roomAllocationService;
    }

    @PutMapping("/internal/room-allocations/{id}/hold")
    public AllocationResponse hold(@PathVariable long id,
            @Valid @RequestBody HoldRoomsRequest request) {
        return roomAllocationService.hold(id, request);
    }

    @GetMapping("/internal/room-allocations/{id}")
    public AllocationResponse status(@PathVariable long id) {
        return roomAllocationService.status(id);
    }

    @PutMapping("/internal/room-allocations/{id}/confirm")
    public AllocationResponse confirm(@PathVariable long id) {
        return roomAllocationService.confirm(id);
    }

    @PutMapping("/internal/room-allocations/{id}/release")
    public AllocationResponse release(@PathVariable long id) {
        return roomAllocationService.release(id);
    }

    @PutMapping("/internal/room-allocations/{id}/change")
    public AllocationResponse change(@PathVariable long id,
            @Valid @RequestBody ChangeAllocationRequest change) {
        return roomAllocationService.change(id, change);
    }
}
