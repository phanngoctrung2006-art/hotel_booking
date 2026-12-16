package com.hotel.common.dto;

import com.hotel.common.enums.ErrorCode;

public record ApiErrorResponse(ErrorCode code, String message, Object details) {}
