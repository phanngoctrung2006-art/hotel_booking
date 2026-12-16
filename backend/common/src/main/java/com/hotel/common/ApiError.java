package com.hotel.common;

import java.util.Map;
import com.hotel.common.dto.ApiErrorResponse;
import com.hotel.common.enums.ErrorMessage;

public class ApiError extends RuntimeException {
    private final int status;
    private final ErrorMessage errorMessage;
    private final Object details;

    public ApiError(int status, ErrorMessage message) {
        this(status, message, Map.of());
    }

    public ApiError(int status, ErrorMessage message, Object details) {
        super(message.text());
        this.status = status;
        this.errorMessage = message;
        this.details = details;
    }

    public static ApiError invalid(ErrorMessage message) { return new ApiError(400, message); }
    public static ApiError missing() { return new ApiError(404, ErrorMessage.NOT_FOUND); }

    public int status() { return status; }

    public ApiErrorResponse body() {
        return body(errorMessage, details);
    }

    public static ApiErrorResponse body(ErrorMessage message, Object details) {
        return new ApiErrorResponse(message.code(), message.text(), details);
    }
}
