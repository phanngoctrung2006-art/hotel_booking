package com.hotel.common.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum NotificationText {
    VERIFY_EMAIL("Xác minh tài khoản"),
    RESET_PASSWORD("Đặt lại mật khẩu"),
    OTP("Mã của bạn: %s. Mã có hiệu lực 10 phút."),
    BOOKING_CONFIRMED("Đã xác nhận đặt phòng"),
    BOOKING_CANCELLED("Đã hủy đặt phòng");

    private final String text;
}
