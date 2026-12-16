package com.hotel.common.dto;

import java.util.List;

public record PageResponse<T>(List<T> items, long total) {}
