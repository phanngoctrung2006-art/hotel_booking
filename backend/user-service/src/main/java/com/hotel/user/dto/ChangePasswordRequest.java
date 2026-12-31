package com.hotel.user.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

public record ChangePasswordRequest(
        @NotEmpty @Size(max = 72) String currentPassword,
        @NotEmpty @Size(max = 72) String password,
        @NotEmpty @Size(max = 72) String confirmPassword) {}
