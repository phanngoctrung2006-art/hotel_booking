package com.hotel.user.entity;

import com.hotel.user.enums.OtpPurpose;
import jakarta.persistence.*;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import java.io.Serializable;

@Entity
@Table(name = "verification")
@IdClass(VerificationCode.Key.class)
@Getter
@Accessors(fluent = true)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class VerificationCode {
    public record Key(String email, OtpPurpose purpose) implements Serializable {}

    @Id
    private String email;
    @Id
    @Enumerated(EnumType.STRING)
    private OtpPurpose purpose;
    @Column(name = "hash")
    private String passwordHash;
    private Instant expiresAt;
    private int attempts;

    public VerificationCode(String email, OtpPurpose purpose) {
        this.email = email;
        this.purpose = purpose;
    }

    public boolean recentlyIssued(Instant now) {
        return expiresAt != null && expiresAt.isAfter(now.plus(9, ChronoUnit.MINUTES));
    }

    public void issue(String hash, Instant now) {
        passwordHash = hash;
        expiresAt = now.plus(10, ChronoUnit.MINUTES);
        attempts = 0;
    }

    public void recordFailure() {
        attempts++;
    }
}
