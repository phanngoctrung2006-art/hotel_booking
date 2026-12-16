package com.hotel.common.enums;

public enum ErrorCode {
    ACCOUNT_ALREADY_REGISTERED("Tài khoản đã được đăng ký"),
    ACCOUNT_EXISTS("Tài khoản đã tồn tại"),
    ALLOCATION_CONFLICT("Xung đột giữ phòng"),
    ALLOCATION_NOT_BOOKED("Phòng chưa được chốt"),
    BOOKING_NOT_APPROVABLE("Đơn không thể xác nhận"),
    BOOKING_NOT_CANCELLABLE("Không thể hủy đơn đặt phòng"),
    CANCELLATION_DEADLINE_PASSED("Đã quá hạn hủy"),
    CHANGE_IN_PROGRESS("Đang xử lý thay đổi"),
    CHANGE_NOT_ALLOWED("Không thể đổi ngày"),
    CHANGE_UNAVAILABLE("Không còn phòng cho ngày mới"),
    CHECK_IN_REQUIRED("Cần nhận phòng trước"),
    CHECK_IN_TOO_EARLY("Chưa đến giờ nhận phòng"),
    EMAIL_UNAVAILABLE("Chưa gửi được email"),
    FILE_TOO_LARGE("Tệp quá lớn"),
    FORBIDDEN("Không có quyền"),
    GOOGLE_UNAVAILABLE("Đăng nhập Google chưa khả dụng"),
    IDEMPOTENCY_KEY_REUSED("Mã yêu cầu đã được dùng"),
    IDENTITY_UNAVAILABLE("Chưa xác minh được tài khoản"),
    INSUFFICIENT_ROOMS("Không đủ phòng"),
    INTERNAL_ERROR("Lỗi hệ thống"),
    INVALID_CREDENTIALS("Thông tin đăng nhập không đúng"),
    INVALID_INPUT("Dữ liệu không hợp lệ"),
    INVALID_STAY_STATUS("Trạng thái lưu trú không hợp lệ"),
    NOTIFICATIONS_UNAVAILABLE("Thông báo chưa khả dụng"),
    NOT_FOUND("Không tìm thấy"),
    OTP_EXPIRED("Mã xác minh đã hết hạn"),
    OTP_INVALID("Mã xác minh không đúng"),
    OTP_RATE_LIMIT("Yêu cầu mã quá nhanh"),
    EMAIL_NOT_VERIFIED("Email chưa xác thực"),
    OTP_REQUIRED("Cần xác minh email"),
    PHOTO_LIMIT("Đã đạt giới hạn số ảnh"),
    QUEUE_UNAVAILABLE("Hàng đợi chưa khả dụng"),
    ROOM_NUMBER_EXISTS("Số phòng đã tồn tại"),
    SIGN_IN_REQUIRED("Cần đăng nhập"),
    SMTP_UNAVAILABLE("Dịch vụ gửi thư chưa khả dụng");

    private final String label;

    ErrorCode(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
