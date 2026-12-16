package com.hotel.room.dto;

import java.util.List;

public record RoomResponse(long id, long room_type_id, String number, boolean active, List<String> photos) {}
