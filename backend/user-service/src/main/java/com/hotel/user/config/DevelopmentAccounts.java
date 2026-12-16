package com.hotel.user.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import com.hotel.user.repository.AccountRepository;
import com.hotel.user.entity.UserAccount;
import com.hotel.common.enums.UserRole;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Component
public class DevelopmentAccounts implements ApplicationRunner {
    private final AccountRepository accounts;
    private final BCryptPasswordEncoder password;
    private final String adminEmail;
    private final String adminPassword;
    private final String customerEmail;
    private final String customerPassword;

    public DevelopmentAccounts(AccountRepository accounts, BCryptPasswordEncoder password,@Value("${HOTEL_LOCAL_ADMIN_EMAIL:}") String adminEmail,
         @Value("${HOTEL_LOCAL_ADMIN_PASSWORD:}") String adminPassword,
         @Value("${HOTEL_LOCAL_CUSTOMER_EMAIL:}") String customerEmail,
         @Value("${HOTEL_LOCAL_CUSTOMER_PASSWORD:}") String customerPassword) {
        this.accounts=accounts;
        this.password=password;
        this.adminEmail=adminEmail;
        this.adminPassword=adminPassword;
        this.customerEmail=customerEmail;
        this.customerPassword=customerPassword;
    }

    @Override
    public void run(ApplicationArguments args) {
        insert(adminEmail,adminPassword,"Quản trị local",UserRole.ADMIN);
        insert(customerEmail,customerPassword,"Khách thử nghiệm",UserRole.CUSTOMER);
    }

    private void insert(String email,String secret,String name,UserRole role) {
        if (email.isBlank() && secret.isBlank()) return;
        if (email.isBlank() || secret.length()<12 || secret.getBytes(StandardCharsets.UTF_8).length>72)
            throw new IllegalArgumentException("Local account requires an email and a password of 12–72 bytes");
        String normalized = email.trim().toLowerCase(Locale.ROOT);
        if (accounts.existsByEmail(normalized)) return;
        try {
            accounts.saveAndFlush(UserAccount.demo(normalized, name, password.encode(secret), role));
        } catch (DataIntegrityViolationException duplicate) {
            if (!accounts.existsByEmail(normalized)) throw duplicate;
        }
    }
}
