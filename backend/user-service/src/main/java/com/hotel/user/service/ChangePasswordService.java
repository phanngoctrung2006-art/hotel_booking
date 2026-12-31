package com.hotel.user.service;

import com.hotel.common.ApiError;
import com.hotel.common.Identity.Actor;
import com.hotel.common.enums.ErrorMessage;
import com.hotel.user.dto.ChangePasswordRequest;
import com.hotel.user.enums.OtpPurpose;
import com.hotel.user.repository.AccountRepository;
import java.nio.charset.StandardCharsets;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class ChangePasswordService {
    private final AccountRepository accounts;
    private final AccountSessions sessions;
    private final BCryptPasswordEncoder encoder;
    private final OtpService codes;

    @Transactional(readOnly = true)
    public boolean hasPassword(Actor actor) {
        return accounts.findById(actor.id())
            .filter(user -> user.verified() && user.email().equals(actor.email()))
            .orElseThrow(() -> new ApiError(401, ErrorMessage.SIGN_IN_REQUIRED))
            .passwordHash() != null;
    }

    @Transactional
    public void change(Actor actor, ChangePasswordRequest request) {
        sessions.validateNewPassword(request.password(), request.confirmPassword());
        var account = accounts.lockAccount(actor.email())
            .filter(user -> user.id() == actor.id() && user.verified())
            .orElseThrow(() -> new ApiError(401, ErrorMessage.SIGN_IN_REQUIRED));
        if (account.passwordHash() == null) {
            throw ApiError.invalid(ErrorMessage.PASSWORD_SETUP_REQUIRED);
        }
        String current = request.currentPassword();
        if (current.getBytes(StandardCharsets.UTF_8).length > 72 || !encoder.matches(current, account.passwordHash())) {
            throw AccountSessions.invalidField("currentPassword", ErrorMessage.CURRENT_PASSWORD_INVALID);
        }
        if (current.equals(request.password())) {
            throw AccountSessions.invalidField("password", ErrorMessage.PASSWORD_UNCHANGED);
        }
        accounts.setPassword(encoder.encode(request.password()), account.email());
        codes.discardCode(account.email(), OtpPurpose.RESET);
        CommitLog.afterCommit(() -> log.info("Password changed userId={}", actor.id()));
    }
}
