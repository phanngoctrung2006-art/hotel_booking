package com.hotel.room.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record RoomTypeRequest(@NotBlank @Size(max=100) String name,@Positive int capacity,@NotNull @PositiveOrZero BigDecimal basePrice) {}
