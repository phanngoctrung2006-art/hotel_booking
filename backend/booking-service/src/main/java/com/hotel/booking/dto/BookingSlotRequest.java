package com.hotel.booking.dto;

import jakarta.validation.constraints.*;
import jakarta.validation.Valid;
import java.util.List;

public record BookingSlotRequest(@NotBlank @Size(max=64) String slotId, @Positive long roomTypeId, @NotEmpty @Size(max=12) List<@NotNull @Valid GuestRequest> guests) {}
