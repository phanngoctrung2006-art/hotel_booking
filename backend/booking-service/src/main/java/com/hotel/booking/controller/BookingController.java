package com.hotel.booking.controller;

import com.hotel.booking.dto.*;
import com.hotel.booking.dto.BookingOutcome;
import com.hotel.booking.service.CreateBookingService;
import com.hotel.booking.service.ApproveBookingService;
import com.hotel.booking.service.BookingQueryService;
import com.hotel.booking.service.CancelBookingService;
import com.hotel.booking.service.ChangeBookingDatesService;
import com.hotel.common.Identity.Actor;
import java.net.URI;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import com.hotel.common.dto.PageResponse;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {
    private final ApproveBookingService approveBookingService;
    private final CreateBookingService createBookingService;
    private final BookingQueryService bookingQueryService;
    private final CancelBookingService cancelBookingService;
    private final ChangeBookingDatesService changeBookingDatesService;

    public BookingController(ApproveBookingService approveBookingService, CreateBookingService createBookingService, BookingQueryService bookingQueryService, CancelBookingService cancelBookingService, ChangeBookingDatesService changeBookingDatesService) {
        this.approveBookingService = approveBookingService;
        this.createBookingService = createBookingService;
        this.bookingQueryService = bookingQueryService;
        this.cancelBookingService = cancelBookingService;
        this.changeBookingDatesService = changeBookingDatesService;
    }

    @PostMapping
    public ResponseEntity<BookingResult> create(@AuthenticationPrincipal Actor actor,
            @RequestHeader("Idempotency-Key") String key,
            @Valid @RequestBody CreateBookingRequest request) {
        return response(createBookingService.create(actor, key, request), true);
    }

    @GetMapping
    public PageResponse<BookingResponse> list(@AuthenticationPrincipal Actor actor,
            @RequestParam(defaultValue="0") int page,
            @RequestParam(defaultValue="12") int size,
            @RequestParam(defaultValue="") String status) {
        return bookingQueryService.list(actor, page, size, status);
    }

    @GetMapping("/{id}")
    public BookingResponse detail(@AuthenticationPrincipal Actor actor,
            @PathVariable long id) {
        return bookingQueryService.detail(actor, id);
    }

    @PatchMapping("/{id}/approve")
    public BookingResponse approve(@AuthenticationPrincipal Actor actor, @PathVariable long id) {
        return approveBookingService.approve(actor, id);
    }

    @PatchMapping("/{id}/cancel")
    public ResponseEntity<BookingResult> cancel(@AuthenticationPrincipal Actor actor,
            @PathVariable long id) {
        return response(cancelBookingService.cancel(actor, id), true);
    }

    @PatchMapping("/{id}/dates")
    public ResponseEntity<BookingResult> changeDates(@AuthenticationPrincipal Actor actor,
            @PathVariable long id,
            @Valid @RequestBody ChangeBookingDatesRequest dates) {
        return response(changeBookingDatesService.changeDates(actor, id, dates), false);
    }

    private ResponseEntity<BookingResult> response(BookingOutcome outcome, boolean includeLocation) {
        int status = switch (outcome.kind()) {
            case CONFIRMED -> 201;
            case COMPLETE -> 200;
            case PENDING -> 202;
            case REJECTED, EXPIRED -> 409;
            case NOT_FOUND -> 404;
        };
        var response = ResponseEntity.status(status);
        if (includeLocation && outcome.body() instanceof BookingResponse booking) {
            response.location(URI.create("/api/bookings/" + booking.id()));
        }
        return response.body(outcome.body());
    }
}
