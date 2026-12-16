package com.hotel.user.entity;

import com.hotel.common.enums.UserRole;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

@Entity
@Table(name = "users")
@Getter
@Accessors(fluent = true)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserAccount {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;
    private String email;
    private String name;
    private String passwordHash;
    private boolean verified;
    private String googleSubject;
    @Enumerated(EnumType.STRING)
    private UserRole role = UserRole.CUSTOMER;
    private long hotelId;

    public static UserAccount registration(String email, String name, String passwordHash) {
        var account = new UserAccount();
        account.email = email;
        account.updateRegistration(name, passwordHash);
        return account;
    }

    public void updateRegistration(String name, String passwordHash) {
        if (verified) throw new IllegalStateException("Verified accounts cannot be registered again");
        this.name = name;
        this.passwordHash = passwordHash;
    }

    public void linkGoogle(String subject) {
        this.googleSubject = subject;
    }

    public static UserAccount google(String email, String name, String subject) {
        var account = registration(email, name, null);
        account.googleSubject = subject;
        account.verified = true;
        return account;
    }

    public static UserAccount demo(String email, String name, String hash, UserRole role) {
        var account = registration(email, name, hash);
        account.role = role;
        account.verified = true;
        return account;
    }
}
