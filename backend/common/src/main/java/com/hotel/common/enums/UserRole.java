package com.hotel.common.enums;

public enum UserRole {
    ADMIN("Quản trị viên"),
    STAFF("Nhân viên khách sạn"),
    CUSTOMER("Khách hàng");

    private final String label;

    UserRole(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
