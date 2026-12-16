package com.hotel.booking.dto;

import com.hotel.booking.enums.StayAction;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record StayRequest(@Positive long roomId, @NotNull StayAction action) {}
