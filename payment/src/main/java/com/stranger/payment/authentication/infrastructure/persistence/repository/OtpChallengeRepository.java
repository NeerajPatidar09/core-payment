package com.stranger.payment.authentication.infrastructure.persistence.repository;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import com.stranger.payment.authentication.infrastructure.persistence.OtpChallengeEntity;
import com.stranger.payment.authentication.infrastructure.persistence.enums.OtpChallengeStatus;

import java.util.Optional;

public interface OtpChallengeRepository
        extends JpaRepository<OtpChallengeEntity, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
                SELECT o
                FROM OtpChallengeEntity o
                WHERE o.challengeRef = :challengeRef
            """)
    Optional<OtpChallengeEntity> findByChallengeRefForUpdate(
            @Param("challengeRef") String challengeRef);

    Optional<OtpChallengeEntity> findTopByMobileHashAndPurposeAndStatusOrderByCreatedAtDesc(
            String mobileHash,
            com.stranger.payment.authentication.infrastructure.persistence.enums.OtpPurpose purpose,
            OtpChallengeStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
                SELECT o
                FROM OtpChallengeEntity o
                WHERE o.challengeRef = :challengeRef
            """)
    Optional<OtpChallengeEntity> findByChallengeRefForResend(@Param("challengeRef") String challengeRef);

    Optional<OtpChallengeEntity> findByChallengeRef(String challengeRef);
}
