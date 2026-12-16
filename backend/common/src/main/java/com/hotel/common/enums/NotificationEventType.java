package com.hotel.common.enums;

import com.fasterxml.jackson.annotation.JsonValue;

public enum NotificationEventType {
    OTP("Mã xác minh (OTP)"),
    BOOKING_CONFIRMED("Xác nhận đặt phòng"),
    BOOKING_CANCELLED("Hủy đặt phòng");

    private final String label;

    NotificationEventType(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }


    @JsonValue
    public String wireName() {
        return name();
    }

    public static NotificationEventType fromWire(String value) {
        if (value == null) return null;
        try {
            return valueOf(value);
        } catch (IllegalArgumentException unknown) {
            return null;
        }
    }
}
