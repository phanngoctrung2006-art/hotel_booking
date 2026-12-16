package com.hotel.notification.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.hotel.common.enums.NotificationEventType;

public record NotificationEvent(String eventId, NotificationEventType type, Long bookingId, Long userId, String email, String subject, String message) {
    // Read type as a String first so HTTP callers keep the same validation/error behavior.
    @JsonCreator(mode = JsonCreator.Mode.PROPERTIES)
    public static NotificationEvent fromWire(@JsonProperty("eventId") String eventId,
            @JsonProperty("type") String type, @JsonProperty("bookingId") Long bookingId,
            @JsonProperty("userId") Long userId, @JsonProperty("email") String email,
            @JsonProperty("subject") String subject, @JsonProperty("message") String message) {
        return new NotificationEvent(eventId, NotificationEventType.fromWire(type), bookingId,
            userId, email, subject, message);
    }

    public boolean isOtp() { return type == NotificationEventType.OTP; }
}
