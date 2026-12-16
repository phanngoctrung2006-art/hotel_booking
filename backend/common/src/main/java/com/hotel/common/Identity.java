package com.hotel.common;

import com.hotel.common.enums.UserRole;
import com.hotel.common.enums.ErrorMessage;
import com.nimbusds.jose.*;
import com.nimbusds.jose.crypto.*;
import com.nimbusds.jwt.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.Duration;
import java.net.http.HttpClient;
import java.util.Date;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class Identity {
    private final byte[] key;
    private final byte[] internalKey;
    private final RestClient accounts;

    public Identity(@Value("${HOTEL_JWT_SECRET}") String jwt, @Value("${HOTEL_INTERNAL_SECRET}") String internal,
        @Value("${spring.application.name}") String name,@Value("${USER_URL:http://127.0.0.1:${USER_SERVICE_PORT:8081}}") String userUrl) {
        this.key = jwt.getBytes(StandardCharsets.UTF_8);
        this.internalKey = internal.getBytes(StandardCharsets.UTF_8);
        if (key.length < 32 || internalKey.length < 32) throw new IllegalArgumentException("Local secrets must each be at least 32 bytes");
        var factory=new JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build());
        factory.setReadTimeout(Duration.ofSeconds(5));
        accounts="user-service".equals(name)?null:RestClient.builder().baseUrl(userUrl)
            .requestFactory(factory).defaultHeader("X-Internal-Key",internal).build();
    }

    public record Actor(long id, String email, UserRole role, long hotelId, String name) {
        public void require(UserRole expected) {
            if (!role.equals(expected)) throw new ApiError(403, ErrorMessage.FORBIDDEN);
        }
    }

    public String issue(Actor actor) {
        try {
            Instant now = Instant.now();
            var claims = new JWTClaimsSet.Builder().issuer("hotel-local").subject(Long.toString(actor.id()))
                .claim("email", actor.email()).claim("role", actor.role().name()).claim("hotelId", actor.hotelId()).claim("name", actor.name())
                .issueTime(Date.from(now)).expirationTime(Date.from(now.plusSeconds(3600))).build();
            var token = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
            token.sign(new MACSigner(key));
            return token.serialize();
        } catch (JOSEException e) { throw new IllegalStateException(e); }
    }

    public Actor actor(String authorization) {
        Actor actor;
        try {
            if (authorization == null || !authorization.startsWith("Bearer ")) throw new IllegalArgumentException();
            var token = SignedJWT.parse(authorization.substring(7));
            var c = token.getJWTClaimsSet();
            if (!JWSAlgorithm.HS256.equals(token.getHeader().getAlgorithm()) || !token.verify(new MACVerifier(key))
                || !"hotel-local".equals(c.getIssuer()) || !c.getExpirationTime().toInstant().isAfter(Instant.now())) {
                throw new IllegalArgumentException();
            }
            actor=new Actor(Long.parseLong(c.getSubject()),c.getStringClaim("email"),UserRole.valueOf(c.getStringClaim("role")),c.getLongClaim("hotelId"), c.getStringClaim("name"));
        } catch (Exception e) { throw new ApiError(401, ErrorMessage.SIGN_IN_REQUIRED); }
        if (accounts==null || UserRole.CUSTOMER.equals(actor.role())) return actor;
        try {
            Actor current=accounts.get().uri("/api/auth/internal/actors/{id}",actor.id()).retrieve().body(Actor.class);
            if(current==null) throw new ApiError(403, ErrorMessage.ACCOUNT_PERMISSIONS_CHANGED);
            return current;
        } catch(RestClientException e) {
            throw new ApiError(503, ErrorMessage.IDENTITY_UNAVAILABLE);
        }
    }

    public void internal(String secret) {
        if (secret == null || !MessageDigest.isEqual(internalKey, secret.getBytes(StandardCharsets.UTF_8)))
            throw new ApiError(403, ErrorMessage.INVALID_INTERNAL_REQUEST);
    }
}
