package com.hotel.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ResetPasswordRequest(@NotBlank @Email @Size(max = 254) String email, String code,
        String password, String confirmPassword) {}
