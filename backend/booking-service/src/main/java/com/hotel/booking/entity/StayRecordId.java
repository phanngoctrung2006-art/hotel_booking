package com.hotel.booking.entity;

import java.io.Serializable;

public record StayRecordId(long bookingId, long roomId) implements Serializable {}
