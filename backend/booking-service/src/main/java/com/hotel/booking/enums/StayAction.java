package com.hotel.booking.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum StayAction {
    CHECK_IN("check-in", "Nhận phòng"),
    CHECK_OUT("check-out", "Trả phòng"),
    UNKNOWN(null, "Thao tác không hợp lệ");

    private final String wireValue;
    private final String label;

    StayAction(String wireValue, String label) {
        this.wireValue = wireValue;
        this.label = label;
    }

    public String label() {
        return label;
    }

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static StayAction fromWire(String value) {
        if (value == null || value.isBlank()) return null;
        if (CHECK_IN.wireValue.equals(value)) return CHECK_IN;
        if (CHECK_OUT.wireValue.equals(value)) return CHECK_OUT;
        // Preserve domain validation after checking booking status and room assignment.
        return UNKNOWN;
    }

    @JsonValue
    public String wireValue() {
        return wireValue;
    }
}
