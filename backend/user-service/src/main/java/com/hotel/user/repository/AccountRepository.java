package com.hotel.user.repository;

import com.hotel.user.entity.UserAccount;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

public interface AccountRepository extends JpaRepository<UserAccount, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from UserAccount u where u.email = ?1")
    Optional<UserAccount> lockAccount(String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from UserAccount u where u.googleSubject = ?1")
    List<UserAccount> lockGoogleAccount(String subject);

    List<UserAccount> findByRoleOrderByNameAscIdAsc(com.hotel.common.enums.UserRole role);

    List<UserAccount> findByEmail(String email);
    List<UserAccount> findByIdAndVerifiedTrue(long userId);
    UserAccount getByEmail(String email);
    boolean existsByEmail(String email);

    @Transactional
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update UserAccount u set u.verified = true where u.email = ?1")
    int verifyUser(String email);

    @Transactional
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update UserAccount u set u.passwordHash = ?1 where u.email = ?2")
    int setPassword(String passwordHash, String email);

    @Transactional
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update UserAccount u set u.role = com.hotel.common.enums.UserRole.STAFF, u.hotelId = ?1
            where u.email = ?2 and u.verified = true and u.role <> com.hotel.common.enums.UserRole.ADMIN
            """)
    int assignStaff(long hotelId, String email);
    @Transactional
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
        update UserAccount u set u.role = com.hotel.common.enums.UserRole.CUSTOMER, u.hotelId = 0
        where u.id = ?1 and u.role = com.hotel.common.enums.UserRole.STAFF
        """)
    int revokeStaff(long id);
}
