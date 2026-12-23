package com.hotel.user.service;

import lombok.extern.slf4j.Slf4j;
import com.hotel.common.enums.ErrorMessage;
import com.hotel.user.enums.OtpPurpose;

import com.hotel.common.*;
import java.util.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import com.hotel.user.dto.*;
import com.hotel.user.repository.AccountRepository;
import com.hotel.user.entity.UserAccount;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Slf4j
public class RegistrationService {
    private final AccountSessions accountSessions;
    private final OtpService otpService;
    private final AccountRepository repository;
    private final BCryptPasswordEncoder encoder;


    @Transactional
    public OtpSentResponse register(RegisterRequest input) {
        String email = accountSessions.emailForNewCredentials(input.email());
        String name = accountSessions.registrationName(input.name());
        accountSessions.validateNewPassword(input.password(), input.confirmPassword());
        var existing = repository.lockAccount(email);
        if (existing.isPresent() && !existing.get().verified())
            throw new ApiError(409, ErrorMessage.EMAIL_NOT_VERIFIED);
        if (existing.isPresent())
            throw new ApiError(409, ErrorMessage.ACCOUNT_EXISTS);
        String hash = encoder.encode(input.password());
        try {
            var account = repository.saveAndFlush(UserAccount.registration(email, name, hash));
            CommitLog.afterCommit(() -> log.info("Registration created userId={}", account.id()));
        } catch (DataIntegrityViolationException duplicate) {
            throw new ApiError(409, ErrorMessage.ACCOUNT_EXISTS);
        }
        return new OtpSentResponse(true, otpService.sendCode(email, OtpPurpose.REGISTER));
    }

    @Transactional
    public OtpSentResponse resume(CredentialsRequest input) {
        String email = accountSessions.email(input.email());
        var account = repository.lockAccount(email).orElseThrow(ApiError::missing);
        if (account.verified()) throw new ApiError(409, ErrorMessage.ACCOUNT_EXISTS);
        otpService.discardCode(email, OtpPurpose.REGISTER);
        return new OtpSentResponse(true, otpService.sendCode(email, OtpPurpose.RESUME, true));
    }

    @Transactional
    public OtpSentResponse resend(CredentialsRequest input) {
        String email = accountSessions.email(input.email());
        var account = repository.lockAccount(email).orElseThrow(ApiError::missing);
        if (account.verified()) throw new ApiError(409, ErrorMessage.ACCOUNT_EXISTS);
        var purpose = otpService.hasCode(email, OtpPurpose.RESUME) ? OtpPurpose.RESUME : OtpPurpose.REGISTER;
        return new OtpSentResponse(true, otpService.sendCode(email, purpose, true));
    }

    @Transactional(noRollbackFor = ApiError.class)
    public OtpSentResponse verifyForRecovery(CredentialsRequest input) {
        String email = accountSessions.email(input.email());
        var account = repository.lockAccount(email).orElseThrow(ApiError::missing);
        if (account.verified()) throw new ApiError(409, ErrorMessage.ACCOUNT_EXISTS);
        otpService.acceptCode(email, OtpPurpose.RESUME, input.code());
        java.time.Instant expiresAt;
        try {
            expiresAt = otpService.sendCode(email, OtpPurpose.RESET, true);
        } catch (ApiError failure) {
            org.springframework.transaction.interceptor.TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            throw failure;
        }
        account.updateRegistration(account.name(), null);
        repository.verifyUser(email);
        return new OtpSentResponse(true, expiresAt);
    }

    @Transactional(noRollbackFor = ApiError.class)
    public SessionResponse verify(VerifyEmailRequest input) {
        String email = accountSessions.email(input.email());
        var account = repository.lockAccount(email).orElseThrow(ApiError::missing);
        if (account.verified()) throw new ApiError(409, ErrorMessage.ACCOUNT_EXISTS);
        boolean resumed = otpService.hasCode(email, OtpPurpose.RESUME);
        if (resumed) accountSessions.validateNewPassword(input.password(), input.confirmPassword());
        otpService.acceptCode(email, resumed ? OtpPurpose.RESUME : OtpPurpose.REGISTER, input.code());
        if (resumed) account.updateRegistration(account.name(), encoder.encode(input.password()));
        repository.verifyUser(email);
        var verified = repository.getByEmail(email);
        var session = accountSessions.session(verified);
        CommitLog.afterCommit(() -> log.info("Registration verified userId={}", verified.id()));
        return session;
    }
}
