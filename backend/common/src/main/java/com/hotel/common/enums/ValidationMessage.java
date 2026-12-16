package com.hotel.common.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ValidationMessage {
    REQUIRED("Vui lòng nhập thông tin bắt buộc."),
    EMAIL("Nhập email hợp lệ."),
    SIZE("Độ dài hoặc số lượng chưa hợp lệ."),
    POSITIVE("Giá trị phải lớn hơn 0."),
    NON_NEGATIVE("Giá trị phải từ 0 trở lên."),
    INVALID("Giá trị chưa hợp lệ.");

    private final String text;

    public static ValidationMessage forConstraint(String code) {
        if (code == null) return INVALID;
        return switch (code) {
            case "NotNull", "NotBlank", "NotEmpty" -> REQUIRED;
            case "Email" -> EMAIL;
            case "Size" -> SIZE;
            case "Positive" -> POSITIVE;
            case "PositiveOrZero" -> NON_NEGATIVE;
            default -> INVALID;
        };
    }
}
