package com.hotel.common.enums;

public enum ErrorMessage {
    ACCOUNT_ALREADY_REGISTERED(ErrorCode.ACCOUNT_ALREADY_REGISTERED, "Email đã có tài khoản. Hãy đăng nhập bằng mật khẩu."),
    ACCOUNT_EXISTS(ErrorCode.ACCOUNT_EXISTS, "Email này đã có tài khoản."),
    ACCOUNT_PERMISSIONS_CHANGED(ErrorCode.FORBIDDEN, "Quyền tài khoản đã thay đổi."),
    ALLOCATION_CONFLICT(ErrorCode.ALLOCATION_CONFLICT, "Dữ liệu giữ phòng đã thay đổi."),
    ALLOCATION_NOT_BOOKED(ErrorCode.ALLOCATION_NOT_BOOKED, "Phòng chưa được xác nhận."),
    AMENITY_LIMIT_EXCEEDED(ErrorCode.INVALID_INPUT, "Tối đa 20 tiện nghi, mỗi mục tối đa 80 ký tự."),
    BOOKING_NOT_APPROVABLE(ErrorCode.BOOKING_NOT_APPROVABLE, "Đơn đã hết hạn hoặc chưa sẵn sàng để xác nhận."),
    BOOKING_NOT_CANCELLABLE(ErrorCode.BOOKING_NOT_CANCELLABLE, "Đơn này chưa thể hủy."),
    BOOKING_STATUS_CHANGED(ErrorCode.BOOKING_NOT_CANCELLABLE, "Trạng thái đơn đã thay đổi."),
    CANCELLATION_DEADLINE_PASSED(ErrorCode.CANCELLATION_DEADLINE_PASSED, "Đã qua hạn hủy đơn."),
    CHANGE_ID_REQUIRED(ErrorCode.INVALID_INPUT, "Thiếu mã yêu cầu đổi ngày."),
    CHANGE_IN_PROGRESS(ErrorCode.CHANGE_IN_PROGRESS, "Đơn đang xử lý một yêu cầu đổi ngày."),
    CHANGE_NOT_ALLOWED(ErrorCode.CHANGE_NOT_ALLOWED, "Đơn không thể đổi ngày lúc này."),
    CHANGE_UNAVAILABLE(ErrorCode.CHANGE_UNAVAILABLE, "Phòng hiện tại không còn trống trong kỳ mới."),
    CHECK_FORM_INPUT(ErrorCode.INVALID_INPUT, "Vui lòng kiểm tra thông tin đã nhập."),
    CHECK_IN_REQUIRED(ErrorCode.CHECK_IN_REQUIRED, "Phòng chưa check-in."),
    CHECK_IN_TOO_EARLY(ErrorCode.CHECK_IN_TOO_EARLY, "Chưa tới giờ nhận phòng."),
    EMAIL_REQUIRED(ErrorCode.INVALID_INPUT, "Nhập địa chỉ email."),
    EMAIL_UNAVAILABLE(ErrorCode.EMAIL_UNAVAILABLE, "Chưa gửi được yêu cầu OTP. Vui lòng thử lại."),
    FILE_TOO_LARGE(ErrorCode.FILE_TOO_LARGE, "Ảnh vượt quá dung lượng cho phép."),
    FORBIDDEN(ErrorCode.FORBIDDEN, "Bạn không có quyền thực hiện thao tác này."),
    GOOGLE_UNAVAILABLE(ErrorCode.GOOGLE_UNAVAILABLE, "Đăng nhập Google chưa được cấu hình."),
    GUEST_DETAILS_REQUIRED(ErrorCode.INVALID_INPUT, "Thiếu thông tin người lưu trú."),
    GUEST_NAME_AND_DOCUMENT_REQUIRED(ErrorCode.INVALID_INPUT, "Nhập họ tên và ảnh giấy tờ cho từng khách."),
    HOTEL_NAME_AND_CITY_REQUIRED(ErrorCode.INVALID_INPUT, "Nhập tên và tỉnh/thành phố."),
    IDEMPOTENCY_KEY_REUSED(ErrorCode.IDEMPOTENCY_KEY_REUSED, "Yêu cầu đã thay đổi."),
    IDENTITY_UNAVAILABLE(ErrorCode.IDENTITY_UNAVAILABLE, "Chưa xác minh được quyền tài khoản."),
    INSUFFICIENT_ROOMS(ErrorCode.INSUFFICIENT_ROOMS, "Không đủ phòng cho lựa chọn của bạn."),
    INTERNAL_ERROR(ErrorCode.INTERNAL_ERROR, "Hệ thống chưa xử lý được yêu cầu."),
    INVALID_ACCOUNT_NAME(ErrorCode.INVALID_INPUT, "Họ và tên tối đa 120 ký tự và không được chứa ký tự điều khiển."),
    INVALID_ALLOCATION_SLOT(ErrorCode.INVALID_INPUT, "Suất phòng hoặc số khách không hợp lệ."),
    INVALID_BOOKING_FILTER(ErrorCode.INVALID_INPUT, "Bộ lọc đơn đặt phòng không hợp lệ."),
    INVALID_BOOKING_SELECTION(ErrorCode.INVALID_INPUT, "Kiểm tra ngày và số phòng đã chọn."),
    INVALID_CREDENTIALS(ErrorCode.INVALID_CREDENTIALS, "Thông tin đăng nhập chưa đúng."),
    INVALID_DAILY_PRICE(ErrorCode.INVALID_INPUT, "Giá theo ngày chưa hợp lệ."),
    INVALID_DOCUMENT_TYPE(ErrorCode.INVALID_INPUT, "Chọn loại giấy tờ hợp lệ."),
    INVALID_EMAIL(ErrorCode.INVALID_INPUT, "Nhập email hợp lệ."),
    INVALID_GOOGLE_CREDENTIAL(ErrorCode.INVALID_INPUT, "Google credential không hợp lệ."),
    INVALID_GUEST_DOCUMENT(ErrorCode.INVALID_INPUT, "Ảnh giấy tờ thiếu hoặc không thuộc người đặt."),
    INVALID_HOTEL(ErrorCode.INVALID_INPUT, "Chọn khách sạn hợp lệ."),
    INVALID_IMAGE_CONTENT(ErrorCode.INVALID_INPUT, "Ảnh quá lớn hoặc bị hỏng."),
    INVALID_IMAGE_SIZE(ErrorCode.INVALID_INPUT, "Ảnh cần có dung lượng tối đa 5 MB."),
    INVALID_INTERNAL_REQUEST(ErrorCode.FORBIDDEN, "Yêu cầu nội bộ không hợp lệ."),
    INVALID_NEW_CHECK_IN(ErrorCode.INVALID_INPUT, "Ngày nhận phòng mới không hợp lệ."),
    INVALID_NEW_STAY_DATES(ErrorCode.INVALID_INPUT, "Nhập ngày lưu trú mới hợp lệ."),
    INVALID_NOTIFICATION_EVENT(ErrorCode.INVALID_INPUT, "Sự kiện không hợp lệ."),
    INVALID_OTP_FORMAT(ErrorCode.OTP_INVALID, "Nhập mã OTP gồm đúng 6 chữ số."),
    INVALID_PAGINATION(ErrorCode.INVALID_INPUT, "Phân trang không hợp lệ."),
    INVALID_PASSWORD_LENGTH(ErrorCode.INVALID_INPUT, "Mật khẩu cần ít nhất 8 ký tự và tối đa 72 byte UTF-8."),
    INVALID_REQUEST(ErrorCode.INVALID_INPUT, "Yêu cầu không hợp lệ."),
    INVALID_ROOM_HOLD(ErrorCode.INVALID_INPUT, "Số phòng hoặc hạn giữ phòng không hợp lệ."),
    INVALID_ROOM_SEARCH_FILTER(ErrorCode.INVALID_INPUT, "Sức chứa hoặc khoảng giá không hợp lệ."),
    INVALID_ROOM_TYPE(ErrorCode.INVALID_INPUT, "Thông tin loại phòng chưa hợp lệ."),
    INVALID_STAY_ACTION(ErrorCode.INVALID_INPUT, "Thao tác lưu trú không hợp lệ."),
    INVALID_STAY_LENGTH(ErrorCode.INVALID_INPUT, "Chọn kỳ lưu trú từ 1 đến 30 đêm."),
    INVALID_STAY_STATUS(ErrorCode.INVALID_STAY_STATUS, "Đơn chưa đủ điều kiện thực hiện thao tác."),
    NAME_REQUIRED(ErrorCode.INVALID_INPUT, "Nhập họ và tên."),
    NOTIFICATIONS_UNAVAILABLE(ErrorCode.NOTIFICATIONS_UNAVAILABLE, "Thông báo hiện chưa sẵn sàng."),
    NOT_FOUND(ErrorCode.NOT_FOUND, "Không tìm thấy dữ liệu."),
    OTP_EXPIRED(ErrorCode.OTP_EXPIRED, "Hãy yêu cầu mã mới."),
    OTP_INVALID(ErrorCode.OTP_INVALID, "Mã xác minh chưa đúng."),
    OTP_RATE_LIMIT(ErrorCode.OTP_RATE_LIMIT, "Hãy đợi một phút trước khi yêu cầu mã mới."),
    EMAIL_NOT_VERIFIED(ErrorCode.EMAIL_NOT_VERIFIED, "Email hiện tại chưa được xác thực, vui lòng xác thực."),
    OTP_REQUIRED(ErrorCode.OTP_REQUIRED, "Hãy xác minh email."),
    PASSWORD_CONFIRMATION_REQUIRED(ErrorCode.INVALID_INPUT, "Nhập lại mật khẩu."),
    PASSWORD_REQUIRED(ErrorCode.INVALID_INPUT, "Nhập mật khẩu."),
    CURRENT_PASSWORD_INVALID(ErrorCode.INVALID_INPUT, "Mật khẩu hiện tại chưa đúng."),
    PASSWORD_UNCHANGED(ErrorCode.INVALID_INPUT, "Mật khẩu mới phải khác mật khẩu hiện tại."),
    PASSWORD_SETUP_REQUIRED(ErrorCode.INVALID_INPUT, "Tài khoản chưa có mật khẩu. Hãy đặt mật khẩu qua email."),
    PASSWORDS_DO_NOT_MATCH(ErrorCode.INVALID_INPUT, "Hai mật khẩu không khớp."),
    PHOTO_LIMIT(ErrorCode.PHOTO_LIMIT, "Chỉ lưu tối đa 12 ảnh."),
    QUEUE_UNAVAILABLE(ErrorCode.QUEUE_UNAVAILABLE, "Hàng đợi hiện chưa sẵn sàng."),
    ROOM_CAPACITY_EXCEEDED(ErrorCode.INVALID_INPUT, "Vượt quá sức chứa của loại phòng."),
    ROOM_NUMBER_EXISTS(ErrorCode.ROOM_NUMBER_EXISTS, "Số phòng đã tồn tại trong khách sạn."),
    ROOM_NUMBER_REQUIRED(ErrorCode.INVALID_INPUT, "Nhập số phòng."),
    ROOM_STATUS_REQUIRED(ErrorCode.INVALID_INPUT, "Thiếu trạng thái phòng."),
    ROOM_TYPE_HOTEL_MISMATCH(ErrorCode.INVALID_INPUT, "Loại phòng không thuộc khách sạn đã chọn."),
    SIGN_IN_REQUIRED(ErrorCode.SIGN_IN_REQUIRED, "Vui lòng đăng nhập lại."),
    SMTP_UNAVAILABLE(ErrorCode.SMTP_UNAVAILABLE, "SMTP chưa được cấu hình."),
    STAY_ROOM_REQUIRED(ErrorCode.INVALID_INPUT, "Chọn phòng cần check-in hoặc check-out."),
    UNREADABLE_IMAGE(ErrorCode.INVALID_INPUT, "Ảnh không đọc được."),
    UNSUPPORTED_IMAGE_FORMAT(ErrorCode.INVALID_INPUT, "Chỉ chấp nhận ảnh PNG hoặc JPEG.");

    private final ErrorCode code;
    private final String text;

    ErrorMessage(ErrorCode code, String text) {
        this.code = code;
        this.text = text;
    }

    public ErrorCode code() {
        return code;
    }

    public String text() {
        return text;
    }
}
