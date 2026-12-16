package com.hotel.user.service;

import com.hotel.user.mapper.SessionMapper;
import com.hotel.common.enums.ErrorMessage;

import com.hotel.common.*;
import java.net.IDN;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;
import java.util.*;
import com.hotel.user.dto.*;
import com.hotel.user.entity.UserAccount;
import com.hotel.common.Identity.Actor;
import org.springframework.stereotype.Service;

@Service
public class AccountSessions {
    private static final Pattern EMAIL_SHAPE = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private static final Pattern DOMAIN_SHAPE = Pattern.compile(
        "^(?:[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?\\.)+[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?$");
    private final Identity identity;

    private final SessionMapper mapper;

    public AccountSessions(Identity identity, SessionMapper mapper) {
        this.mapper = mapper;
        this.identity = identity;
    }

    SessionResponse session(UserAccount user) {
        var actor=actor(user);
        return mapper.toResponse(identity.issue(actor), actor, user.name());
    }

    Identity.Actor actor(UserAccount user) {
        return new Identity.Actor(user.id(),user.email(),user.role(),user.hotelId(),user.name());
    }

    ApiError unauthenticated() { return new ApiError(401, ErrorMessage.INVALID_CREDENTIALS); }

    String email(String value) {
        String normalized = value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
        if (normalized.isEmpty()) throw invalidField("email", ErrorMessage.EMAIL_REQUIRED);
        if (normalized.length() > 254 || !EMAIL_SHAPE.matcher(normalized).matches())
            throw invalidField("email", ErrorMessage.INVALID_EMAIL);
        return normalized;
    }

    String emailForNewCredentials(String value) {
        String normalized = email(value);
        String domain = normalized.substring(normalized.indexOf('@') + 1);
        try {
            String ascii = IDN.toASCII(domain, IDN.USE_STD3_ASCII_RULES).toLowerCase(Locale.ROOT);
            if (ascii.length() <= 253 && DOMAIN_SHAPE.matcher(ascii).matches()) return normalized;
        } catch (IllegalArgumentException invalidDomain) {
            // Preserve the same validation response for disallowed DNS label syntax.
        }
        throw invalidField("email", ErrorMessage.INVALID_EMAIL);
    }

    String registrationName(String value) {
        String name = value == null ? "" : value.strip();
        if (name.isEmpty()) throw invalidField("name", ErrorMessage.NAME_REQUIRED);
        if (name.codePointCount(0, name.length()) > 120 || name.codePoints().anyMatch(Character::isISOControl))
            throw invalidField("name", ErrorMessage.INVALID_ACCOUNT_NAME);
        return name;
    }

    void validateNewPassword(String password, String confirmation) {
        if (password == null || password.isEmpty()) throw invalidField("password", ErrorMessage.PASSWORD_REQUIRED);
        if (password.codePointCount(0, password.length()) < 8 || password.getBytes(StandardCharsets.UTF_8).length > 72)
            throw invalidField("password", ErrorMessage.INVALID_PASSWORD_LENGTH);
        if (confirmation == null || confirmation.isEmpty())
            throw invalidField("confirmPassword", ErrorMessage.PASSWORD_CONFIRMATION_REQUIRED);
        if (!password.equals(confirmation))
            throw invalidField("confirmPassword", ErrorMessage.PASSWORDS_DO_NOT_MATCH);
    }

    static ApiError invalidField(String field, ErrorMessage message) {
        return new ApiError(400, message, List.of(Map.of("field", field, "message", message.text())));
    }
}
