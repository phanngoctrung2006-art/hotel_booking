package com.hotel.room.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;

public record ChangeAllocationRequest(@NotBlank String changeId, @NotNull LocalDate checkIn, @NotNull LocalDate checkOut) {}
