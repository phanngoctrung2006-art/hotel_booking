package com.hotel.user.enums;

public enum OtpPurpose {
    REGISTER("Xác minh đăng ký"),
    RESUME("Tiếp tục xác minh đăng ký"),
    RESET("Đặt lại mật khẩu");

    private final String label;

    OtpPurpose(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
