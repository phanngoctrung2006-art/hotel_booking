package com.hotel.booking.dto;

public record BookingOutcome(Kind kind, BookingResult body) {
    public enum Kind {
        CONFIRMED("Đã xác nhận đơn đặt phòng"),
        COMPLETE("Đã hoàn tất yêu cầu"),
        PENDING("Đang xử lý yêu cầu"),
        REJECTED("Yêu cầu bị từ chối"),
        EXPIRED("Yêu cầu đã hết hạn"),
        NOT_FOUND("Không tìm thấy khách sạn");

        private final String label;

        Kind(String label) {
            this.label = label;
        }

        public String label() {
            return label;
        }
    }
}
