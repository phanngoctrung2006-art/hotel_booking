package com.hotel.room.dto;

import jakarta.validation.constraints.*;

public record AllocationSlotRequest(@NotBlank String slotId, @Positive long roomTypeId, @Positive int guests) {}
