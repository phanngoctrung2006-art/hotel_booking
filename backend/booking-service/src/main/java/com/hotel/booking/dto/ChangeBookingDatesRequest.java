package com.hotel.booking.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;

public record ChangeBookingDatesRequest(@NotNull LocalDate checkIn, @NotNull LocalDate checkOut) {}
