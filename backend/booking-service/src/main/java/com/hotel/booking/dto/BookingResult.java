package com.hotel.booking.dto;

public sealed interface BookingResult permits BookingResponse, BookingFailure {}
