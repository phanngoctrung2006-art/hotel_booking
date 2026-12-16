package com.hotel.booking.controller;

import com.hotel.booking.dto.BookingResponse;
import com.hotel.booking.service.StayService;
import com.hotel.common.Identity.Actor;
import java.util.Map;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import com.hotel.booking.dto.StayRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/bookings")
public class StayController {
    private final StayService stayService;

    public StayController(StayService stayService) {
        this.stayService = stayService;
    }

    @PatchMapping("/{id}/stay")
    public BookingResponse stay(@AuthenticationPrincipal Actor actor,
            @PathVariable long id,
            @Valid @RequestBody StayRequest input) {
        return stayService.stay(actor, id, input);
    }
}
