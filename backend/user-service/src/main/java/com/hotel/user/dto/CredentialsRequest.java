package com.hotel.user.dto;

import jakarta.validation.constraints.*;

public record CredentialsRequest(@NotBlank @Email @Size(max=254) String email, String password, String name, String code) {}
