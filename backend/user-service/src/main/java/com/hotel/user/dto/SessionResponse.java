package com.hotel.user.dto;

import com.hotel.common.enums.UserRole;

public record SessionResponse(String token, User user, String name) {
    public record User(long id, String email, UserRole role, long hotelId) {}
}
