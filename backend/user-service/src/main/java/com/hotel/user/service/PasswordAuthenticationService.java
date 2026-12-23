package com.hotel.user.service;

import lombok.extern.slf4j.Slf4j;
import com.hotel.common.enums.ErrorMessage;

import com.hotel.common.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import com.hotel.user.dto.*;
import com.hotel.user.repository.AccountRepository;
import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Slf4j
public class PasswordAuthenticationService {
    private final AccountSessions accountSessions;
    private final AccountRepository repository;
    private final BCryptPasswordEncoder encoder;


    public SessionResponse login(CredentialsRequest input) {
        String email = accountSessions.email(input.email());
        var matches = repository.findByEmail(email);
        if (matches.isEmpty() || input.password() == null || input.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            log.warn("Authentication rejected reason=INVALID_CREDENTIALS");
            throw accountSessions.unauthenticated();
        }
        var row = matches.get(0);
        if (row.passwordHash() == null || !encoder.matches(input.password(), row.passwordHash())) {
            log.warn("Authentication rejected reason=INVALID_CREDENTIALS");
            throw accountSessions.unauthenticated();
        }
        if (!row.verified()) {
            log.warn("Authentication rejected userId={} reason=EMAIL_NOT_VERIFIED", row.id());
            throw new ApiError(403, ErrorMessage.EMAIL_NOT_VERIFIED);
        }
        var session = accountSessions.session(row);
        log.info("Authentication successful method=PASSWORD userId={} role={}", row.id(), row.role());
        return session;
    }
}
