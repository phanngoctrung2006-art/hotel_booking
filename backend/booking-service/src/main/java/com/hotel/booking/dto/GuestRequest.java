package com.hotel.booking.dto;

import jakarta.validation.constraints.*;

public record GuestRequest(@NotBlank @Size(max=120) String name, @NotBlank String documentId) {}
