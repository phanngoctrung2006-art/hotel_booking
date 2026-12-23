package com.hotel.user.service;

import lombok.extern.slf4j.Slf4j;
import com.hotel.common.enums.ErrorMessage;

import com.hotel.common.*;
import java.util.*;
import org.springframework.dao.DataIntegrityViolationException;
import com.hotel.user.security.GoogleIdentity;
import org.springframework.transaction.annotation.Transactional;
import com.hotel.user.dto.*;
import com.hotel.user.repository.AccountRepository;
import org.springframework.stereotype.Service;
import com.hotel.user.entity.UserAccount;

@Service
@Slf4j
public class GoogleAccountService {
    private final AccountSessions accountSessions;
    private final AccountRepository repository;
    private final GoogleIdentity google;

    public GoogleAccountService(AccountSessions accountSessions, AccountRepository repository, GoogleIdentity google) {
        this.accountSessions = accountSessions;
        this.repository = repository;
        this.google = google;
    }

    @Transactional
    public SessionResponse google(GoogleSignInRequest input) {
        var token = google.verify(input.credential());
        String email = accountSessions.email(token.getClaimAsString("email"));
        String name = Objects.toString(token.getClaimAsString("name"),email);
        if (name.length() > 120) name = name.substring(0,120);
        var bySubject = repository.lockGoogleAccount(token.getSubject());
        if (!bySubject.isEmpty()) return googleSession(bySubject.get(0));
        var existing = repository.lockAccount(email);
        if (existing.isPresent()) {
            var account = existing.get();
            if (!account.verified()) throw new ApiError(403, ErrorMessage.EMAIL_NOT_VERIFIED);
            if (account.googleSubject() != null || !GoogleIdentity.ownsEmail(token, email))
                throw new ApiError(409, ErrorMessage.ACCOUNT_ALREADY_REGISTERED);
            account.linkGoogle(token.getSubject());
            return googleSession(account);
        }
        if (!GoogleIdentity.ownsEmail(token, email))
            throw new ApiError(409, ErrorMessage.ACCOUNT_ALREADY_REGISTERED);
        try {
            repository.saveAndFlush(UserAccount.google(email, name, token.getSubject()));
        } catch (DataIntegrityViolationException e) {
            throw new ApiError(409, ErrorMessage.ACCOUNT_ALREADY_REGISTERED);
        }
        var row = repository.getByEmail(email);
        if (!token.getSubject().equals(row.googleSubject())) throw accountSessions.unauthenticated();
        return googleSession(row);
    }

    private SessionResponse googleSession(UserAccount account) {
        var session = accountSessions.session(account);
        CommitLog.afterCommit(() -> log.info("Authentication successful method=GOOGLE userId={} role={}", account.id(), account.role()));
        return session;
    }
}
