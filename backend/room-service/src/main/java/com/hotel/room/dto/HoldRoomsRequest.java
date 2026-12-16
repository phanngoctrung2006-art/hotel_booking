package com.hotel.room.dto;

import jakarta.validation.constraints.*;
import jakarta.validation.Valid;
import java.util.List;
import java.time.LocalDate;
import java.time.Instant;

public record HoldRoomsRequest(@Positive long hotelId, @NotNull LocalDate checkIn, @NotNull LocalDate checkOut, @NotEmpty @Size(max=20) List<@NotNull @Valid AllocationSlotRequest> slots, @NotNull Instant deadline) {}
