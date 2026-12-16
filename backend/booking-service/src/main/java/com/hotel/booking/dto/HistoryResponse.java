package com.hotel.booking.dto;

import java.time.Instant;

public record HistoryResponse(String status, Instant occurredAt) {}
