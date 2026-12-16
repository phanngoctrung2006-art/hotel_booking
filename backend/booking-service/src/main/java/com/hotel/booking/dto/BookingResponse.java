package com.hotel.booking.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.List;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.hotel.common.dto.AllocationResponse;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record BookingResponse(long id, long hotelId, LocalDate checkIn, LocalDate checkOut,
        String status, String customerName, Instant approvalDeadlineAt, String hotelName, BigDecimal total, String currency,
        Boolean canCancel, Instant cancelDeadlineAt, Instant checkInAt, AllocationResponse allocation,
        BookingFailure failure, List<StayResponse> stays, List<HistoryResponse> history,
        CreateBookingRequest request) implements BookingResult {}
