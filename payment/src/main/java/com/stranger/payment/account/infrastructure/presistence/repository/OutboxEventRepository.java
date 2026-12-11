package com.stranger.payment.account.infrastructure.presistence.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.stranger.payment.account.infrastructure.presistence.OutboxEventEntity;
import com.stranger.payment.account.infrastructure.presistence.enums.OutboxStatus;

import jakarta.persistence.LockModeType;

public interface OutboxEventRepository extends JpaRepository<OutboxEventEntity, Long> {

        Optional<OutboxEventEntity> findByEventId(String eventId);

        List<OutboxEventEntity> findByStatusOrderByCreatedAtAsc(OutboxStatus status);

        List<OutboxEventEntity> findByStatusAndNextAttemptAtLessThanEqualOrderByCreatedAtAsc(OutboxStatus status,
                        Instant currentTime, Pageable pageable);

        List<OutboxEventEntity> findByStatusAndLockedUntilLessThanEqual(OutboxStatus status, Instant currentTime);

        List<OutboxEventEntity> findByStatusAndLockedUntilIsNull(OutboxStatus status);

        long countByStatus(OutboxStatus status);

        /**
         * Claim available events using MySQL 8 row locking.
         *
         * Must execute inside a transaction.
         * SKIP LOCKED allows concurrent publishers to claim different rows.
         */
        @Lock(LockModeType.PESSIMISTIC_WRITE)
        @Query(value = """
                        SELECT * FROM outbox_events WHERE (status = 'PENDING' AND next_attempt_at <= :currentTime)OR (status = 'IN_PROGRESS' AND locked_until <= :currentTime)
                        ORDER BY created_at ASC, id ASC LIMIT :batchSize FOR UPDATE SKIP LOCKED
                        """, nativeQuery = true)
        List<OutboxEventEntity> claimableEvents(@Param("currentTime") Instant currentTime,
                        @Param("batchSize") int batchSize);

        /**
         * Retrieve failed events for operational investigation.
         */
        List<OutboxEventEntity> findByStatusOrderByCreatedAtDesc(OutboxStatus status);
}
