package com.hotel.booking.dto;

import java.time.Instant;

public record StayResponse(long room_id, Instant actual_check_in, Instant actual_check_out) {}
