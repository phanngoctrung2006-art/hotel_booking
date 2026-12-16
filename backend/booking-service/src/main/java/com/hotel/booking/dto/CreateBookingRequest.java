package com.hotel.booking.dto;

import jakarta.validation.constraints.*;
import jakarta.validation.Valid;
import java.util.List;
import java.time.LocalDate;

public record CreateBookingRequest(@Positive long hotelId, @NotNull LocalDate checkIn, @NotNull LocalDate checkOut, @NotEmpty @Size(max=20) List<@NotNull @Valid BookingSlotRequest> slots) {}
