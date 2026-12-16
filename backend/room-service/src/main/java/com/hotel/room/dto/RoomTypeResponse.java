package com.hotel.room.dto;

import java.math.BigDecimal;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record RoomTypeResponse(long id, String name, int capacity, Integer available, BigDecimal priceFrom,
        String imageUrl, Long hotel_id, BigDecimal base_price, List<RoomResponse> rooms) {}
