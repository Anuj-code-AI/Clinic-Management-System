
package com.clinic.otp.repository;

import com.clinic.otp.model.entity.OtpChallenge;
import com.clinic.otp.model.enums.OtpStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface OtpChallengeRepository
        extends JpaRepository<OtpChallenge, UUID> {

    long countByPhoneAndCreatedAtAfter(
            String phone,
            Instant after
    );

    long countByRequestIpAndCreatedAtAfter(
            String requestIp,
            Instant after
    );

    Optional<OtpChallenge> findTopByPhoneAndStatusOrderByCreatedAtDesc(
            String phone,
            OtpStatus status
    );

    @Modifying
    @Query("""
        UPDATE OtpChallenge o
        SET o.status = 'SUPERSEDED'
        WHERE o.phone = :phone
          AND o.status = 'PENDING'
        """)
    int supersedePendingByPhone(@Param("phone") String phone);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT o
        FROM OtpChallenge o
        WHERE o.id = :challengeId
          AND o.phone = :phone
    """)
    Optional<OtpChallenge> findByIdAndPhoneForUpdate(
            @Param("challengeId") UUID challengeId,
            @Param("phone") String phone
    );

}
