package com.hotel.user.repository;

import com.hotel.user.entity.VerificationCode;
import com.hotel.user.enums.OtpPurpose;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface VerificationRepository extends JpaRepository<VerificationCode, VerificationCode.Key> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select v from VerificationCode v where v.email = ?1 and v.purpose = ?2")
    Optional<VerificationCode> lockCode(String email, OtpPurpose purpose);
}
