package com.hotel.room.dto;

import jakarta.validation.constraints.*;

public record HotelRequest(@NotBlank @Size(max=160) String name, @NotBlank @Size(max=100) String city, @Size(max=255) String address, String description, @Size(max=512) String imageUrl, String amenities) {}
