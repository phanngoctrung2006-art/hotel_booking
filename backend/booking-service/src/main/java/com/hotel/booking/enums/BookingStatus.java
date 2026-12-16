package com.hotel.booking.enums;

public enum BookingStatus {
    PENDING("Đang giữ phòng"),
    AWAITING_APPROVAL("Đang chờ nhân viên xác nhận"),
    APPROVAL_PENDING("Đang xử lý xác nhận"),
    CONFIRMED("Đã xác nhận"),
    FAILED("Đặt phòng thất bại"),
    EXPIRED("Đơn đã hết hạn"),
    RELEASE_PENDING("Đang giải phóng phòng giữ chỗ"),
    CANCEL_PENDING("Đang xử lý hủy"),
    CANCELLED("Đã hủy"),
    CHANGE_PENDING("Đang đổi ngày lưu trú"),
    CHECKED_IN("Đã nhận phòng"),
    COMPLETED("Đã hoàn tất lưu trú");

    private final String label;

    BookingStatus(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
