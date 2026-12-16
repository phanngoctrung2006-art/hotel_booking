package com.hotel.booking.dto;

import tools.jackson.databind.JsonNode;

// Keep upstream error codes lossless, including unknown codes in stored Room responses.
public record BookingFailure(String code, String message, JsonNode details) implements BookingResult {}
