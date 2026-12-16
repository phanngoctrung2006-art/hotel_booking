package com.hotel.room.dto;

import jakarta.validation.constraints.*;

public record PhysicalRoomRequest(@Size(max=40) String number, Boolean active) {}
