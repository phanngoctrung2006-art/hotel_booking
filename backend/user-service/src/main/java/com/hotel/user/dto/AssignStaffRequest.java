package com.hotel.user.dto;

import jakarta.validation.constraints.*;

public record AssignStaffRequest(@NotBlank @Email @Size(max=254) String email, @Positive long hotelId) {}
