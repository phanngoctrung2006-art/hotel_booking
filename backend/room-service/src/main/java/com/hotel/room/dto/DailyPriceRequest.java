package com.hotel.room.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.math.BigDecimal;

public record DailyPriceRequest(@NotNull LocalDate date,@NotNull @PositiveOrZero BigDecimal amount) {}
