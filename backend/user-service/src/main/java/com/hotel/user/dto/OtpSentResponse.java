package com.hotel.user.dto;

@com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
public record OtpSentResponse(boolean sent, java.time.Instant expiresAt) {}
