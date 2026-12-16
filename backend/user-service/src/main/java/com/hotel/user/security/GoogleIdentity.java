package com.hotel.user.security;

import com.hotel.common.enums.ErrorMessage;
import com.hotel.common.ApiError;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Component;

@Component
public class GoogleIdentity {
    private final JwtDecoder decoder;

    public GoogleIdentity(@Value("${GOOGLE_CLIENT_ID:}") String clientId) {
        if (clientId.isBlank()) {
            decoder = null;
        } else {
            var google = NimbusJwtDecoder.withJwkSetUri("https://www.googleapis.com/oauth2/v3/certs").build();
            google.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer("https://accounts.google.com"),
                new JwtClaimValidator<List<String>>("aud", audience -> audience != null && audience.contains(clientId))));
            decoder = google;
        }
    }

    public static boolean ownsEmail(Jwt token, String email) {
        String domain = email.substring(email.lastIndexOf('@') + 1);
        return domain.equals("gmail.com") || domain.equalsIgnoreCase(token.getClaimAsString("hd"));
    }

    public Jwt verify(String credential) {
        if (decoder == null) throw new ApiError(503, ErrorMessage.GOOGLE_UNAVAILABLE);
        if (credential == null || credential.length() > 12000) throw ApiError.invalid(ErrorMessage.INVALID_GOOGLE_CREDENTIAL);
        try {
            Jwt token = decoder.decode(credential);
            if (Boolean.TRUE.equals(token.getClaimAsBoolean("email_verified"))) return token;
        } catch (JwtException e) {
            // Return the same error for invalid tokens and unverified email.
        }
        throw new ApiError(401, ErrorMessage.INVALID_CREDENTIALS);
    }
}
