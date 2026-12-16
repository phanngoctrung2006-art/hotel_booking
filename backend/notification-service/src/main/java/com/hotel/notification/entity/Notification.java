package com.hotel.notification.entity;

import java.time.Instant;

public record Notification(String id, String title, String message, Instant createdAt, String readAt) {}
