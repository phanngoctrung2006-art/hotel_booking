package com.hotel.room.entity;

import com.hotel.common.enums.ErrorMessage;
import com.hotel.common.ApiError;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public record Stay(LocalDate checkIn, LocalDate checkOut) {
    public Stay {
        if (checkIn == null || checkOut == null || !checkOut.isAfter(checkIn)
            || ChronoUnit.DAYS.between(checkIn, checkOut) > 30) {
            throw ApiError.invalid(ErrorMessage.INVALID_STAY_LENGTH);
        }
    }
}
