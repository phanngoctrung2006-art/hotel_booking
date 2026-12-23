package com.hotel.user.service;

import lombok.extern.slf4j.Slf4j;
import com.hotel.common.enums.NotificationText;
import com.hotel.common.enums.ErrorMessage;
import com.hotel.user.enums.OtpPurpose;

import com.hotel.common.*;
import java.security.SecureRandom;
import java.util.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import com.hotel.user.dto.*;
import com.hotel.user.entity.VerificationCode;
import com.hotel.user.repository.VerificationRepository;
import org.springframework.stereotype.Service;
import com.hotel.common.client.NotificationClient;
import org.springframework.web.client.RestClientException;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import com.hotel.common.enums.NotificationEventType;

@Service
@RequiredArgsConstructor
@Slf4j
public class OtpService {
    private final Clock clock;
    private final VerificationRepository verificationRepository;
    private final BCryptPasswordEncoder encoder;
    private final SecureRandom random = new SecureRandom();
    private final NotificationClient notification;


    java.time.Instant sendCode(String email, OtpPurpose purpose) {
        return sendCode(email, purpose, false);
    }

    java.time.Instant sendCode(String email, OtpPurpose purpose, boolean reuseActive) {
        var verification = verificationRepository.lockCode(email, purpose)
            .orElseGet(() -> new VerificationCode(email, purpose));
        var now = clock.instant();
        if (reuseActive && verification.expiresAt() != null && verification.expiresAt().isAfter(now))
            return verification.expiresAt();
        if (verification.recentlyIssued(now)) throw new ApiError(429, ErrorMessage.OTP_RATE_LIMIT);
        String code = String.format(Locale.ROOT, "%06d", random.nextInt(1_000_000));
        verification.issue(encoder.encode(code), now);
        verificationRepository.saveAndFlush(verification);
        try {
            String eventId = UUID.randomUUID().toString();
            notification.publish(Map.of("eventId",eventId,"type",NotificationEventType.OTP.name(),
                "email",email,"subject",purpose == OtpPurpose.RESET ? NotificationText.RESET_PASSWORD.getText() : NotificationText.VERIFY_EMAIL.getText(),
                "message",NotificationText.OTP.getText().formatted(code)));
            log.info("OTP event queued purpose={} eventId={}", purpose, eventId);
        } catch (RestClientException e) {
            log.warn("OTP event publish failed purpose={} error={}", purpose, e.getClass().getSimpleName());
            throw new ApiError(503, ErrorMessage.EMAIL_UNAVAILABLE);
        }
        return verification.expiresAt();
    }

    boolean hasCode(String email, OtpPurpose purpose) {
        return verificationRepository.lockCode(email, purpose).isPresent();
    }

    void discardCode(String email, OtpPurpose purpose) {
        verificationRepository.lockCode(email, purpose).ifPresent(verificationRepository::delete);
    }

    void acceptCode(String email, OtpPurpose purpose, String code) {
        var verification = verificationRepository.lockCode(email, purpose)
            .orElseThrow(() -> AccountSessions.invalidField("code", ErrorMessage.OTP_EXPIRED));
        if (!verification.expiresAt().isAfter(clock.instant()) || verification.attempts() >= 5)
            throw AccountSessions.invalidField("code", ErrorMessage.OTP_EXPIRED);
        boolean validFormat = code != null && code.matches("[0-9]{6}");
        if (!validFormat || !encoder.matches(code, verification.passwordHash())) {
            verification.recordFailure();
            log.warn("OTP verification rejected purpose={}", purpose);
            throw AccountSessions.invalidField("code", validFormat ? ErrorMessage.OTP_INVALID : ErrorMessage.INVALID_OTP_FORMAT);
        }
        verificationRepository.delete(verification);
        CommitLog.afterCommit(() -> log.info("OTP verification successful purpose={}", purpose));
    }
}
