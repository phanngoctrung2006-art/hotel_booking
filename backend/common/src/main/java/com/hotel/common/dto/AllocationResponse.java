package com.hotel.common.dto;

import com.hotel.common.enums.AllocationState;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record AllocationResponse(AllocationState state, String hotelName, String timeZone, String expiresAt,
        String currency, String changeId, List<AllocatedRoom> rooms) {}
