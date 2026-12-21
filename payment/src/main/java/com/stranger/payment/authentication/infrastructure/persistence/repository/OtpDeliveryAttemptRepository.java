
package com.stranger.payment.authentication.infrastructure.persistence.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

import com.stranger.payment.authentication.infrastructure.persistence.OtpDeliveryAttemptEntity;
import com.stranger.payment.authentication.infrastructure.persistence.enums.OtpDeliveryAttemptStatus;

public interface OtpDeliveryAttemptRepository extends JpaRepository<OtpDeliveryAttemptEntity, Long> {

        Optional<OtpDeliveryAttemptEntity> findByDeliveryRef(String deliveryRef);

        @Lock(LockModeType.PESSIMISTIC_WRITE)
        @Query("""
                            SELECT a FROM OtpDeliveryAttemptEntity a WHERE a.deliveryRef = :deliveryRef
                        """)
        Optional<OtpDeliveryAttemptEntity> findByDeliveryRefForUpdate(@Param("deliveryRef") String deliveryRef);

        List<OtpDeliveryAttemptEntity> findByChallengeRefOrderByCreatedAtDesc(String challengeRef);

        boolean existsByChallengeRefAndStatusIn(String challengeRef,
                        java.util.Collection<OtpDeliveryAttemptStatus> statuses);

}
