package com.hotel.user.service;

import lombok.extern.slf4j.Slf4j;
import com.hotel.user.enums.OtpPurpose;

import com.hotel.common.*;
import java.util.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import com.hotel.user.dto.*;
import com.hotel.user.repository.AccountRepository;
import org.springframework.stereotype.Service;
import com.hotel.user.entity.UserAccount;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Slf4j
public class PasswordRecoveryService {
    private final AccountSessions accountSessions;
    private final OtpService otpService;
    private final AccountRepository repository;
    private final BCryptPasswordEncoder encoder;


    @Transactional
    public OtpSentResponse forgot(CredentialsRequest input) {
        String email = accountSessions.email(input.email());
        return sendResetCode(email, false);
    }

    @Transactional
    public OtpSentResponse resend(CredentialsRequest input) {
        return sendResetCode(accountSessions.email(input.email()), true);
    }

    private OtpSentResponse sendResetCode(String email, boolean reuseActive) {
        var account = repository.lockAccount(email);
        if (account.isPresent() && !account.get().verified())
            throw new ApiError(403, com.hotel.common.enums.ErrorMessage.EMAIL_NOT_VERIFIED);
        return new OtpSentResponse(true, account.isPresent() ?
            otpService.sendCode(email, OtpPurpose.RESET, reuseActive) : null);
    }

    @Transactional(noRollbackFor = ApiError.class)
    public PasswordResetResponse reset(ResetPasswordRequest input) {
        String email = accountSessions.email(input.email());
        accountSessions.validateNewPassword(input.password(), input.confirmPassword());
        repository.lockAccount(email);
        otpService.acceptCode(email,OtpPurpose.RESET,input.code());
        repository.setPassword(encoder.encode(input.password()), email);
        CommitLog.afterCommit(() -> log.info("Password reset successful"));
        return new PasswordResetResponse(true);
    }
}
