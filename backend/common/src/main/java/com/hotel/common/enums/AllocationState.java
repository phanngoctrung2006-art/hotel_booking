package com.hotel.common.enums;

public enum AllocationState {
    OPEN("Chưa giữ phòng"),
    HELD("Đã giữ chỗ tạm thời"),
    BOOKED("Đã phân phòng"),
    EXPIRED("Giữ chỗ đã hết hạn"),
    RELEASED("Đã giải phóng phòng");

    private final String label;

    AllocationState(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
