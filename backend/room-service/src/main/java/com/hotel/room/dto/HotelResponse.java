package com.hotel.room.dto;

import java.util.List;
import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record HotelResponse(long id, String name, String city, String address, String description,
        String image_url, String time_zone, List<String> photos, List<String> gallery,
        List<String> amenities, List<RoomTypeResponse> types) {}
