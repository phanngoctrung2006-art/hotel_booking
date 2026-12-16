package com.hotel.common.dto;

import java.math.BigDecimal;

public record AllocatedRoom(String slotId, long roomId, String number,
        long roomTypeId, String type, BigDecimal subtotal) {}
