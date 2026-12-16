package com.hotel.user.dto;

import jakarta.validation.constraints.*;

public record GoogleSignInRequest(@NotBlank @Size(max=12000) String credential) {}
