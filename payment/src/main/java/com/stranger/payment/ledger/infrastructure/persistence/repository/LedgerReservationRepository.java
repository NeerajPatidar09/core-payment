package com.stranger.payment.ledger.infrastructure.persistence.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.stranger.payment.ledger.infrastructure.persistence.LedgerReservationEntity;
import com.stranger.payment.ledger.infrastructure.persistence.enums.LedgerReservationStatus;

import jakarta.persistence.LockModeType;

public interface LedgerReservationRepository
        extends JpaRepository<LedgerReservationEntity, Long> {

    Optional<LedgerReservationEntity> findByReservationRef(
            String reservationRef);

    Optional<LedgerReservationEntity> findByIdempotencyKey(
            String idempotencyKey);

    List<LedgerReservationEntity> findByPaymentRef(
            String paymentRef);

    List<LedgerReservationEntity> findByLedgerAccount_IdAndStatus(
            Long ledgerAccountId,
            LedgerReservationStatus status);

    boolean existsByIdempotencyKey(String idempotencyKey);

    /**
     * Lock one reservation before consuming or releasing it.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
                SELECT reservation
                FROM LedgerReservationEntity reservation
                WHERE reservation.id = :reservationId
            """)
    Optional<LedgerReservationEntity> findByIdForUpdate(
            @Param("reservationId") Long reservationId);

    /**
     * Lock reservation using its unique reference.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
                SELECT r
                FROM LedgerReservationEntity r
                WHERE r.reservationRef = :reservationRef
            """)
    Optional<LedgerReservationEntity> findByRefForUpdate(
            @Param("reservationRef") String reservationRef);

    /**
     * Find expired active reservations for reconciliation.
     */
    @Query("""
                SELECT reservation
                FROM LedgerReservationEntity reservation
                WHERE reservation.status = :status
                  AND reservation.expiresAt <= :currentTime
                ORDER BY reservation.expiresAt ASC
            """)
    List<LedgerReservationEntity> findExpiredReservations(
            @Param("status") LedgerReservationStatus status,
            @Param("currentTime") Instant currentTime,
            Pageable pageable);

    /**
     * Lock a batch of expired reservations.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
                SELECT reservation
                FROM LedgerReservationEntity reservation
                WHERE reservation.status = :status
                  AND reservation.expiresAt <= :currentTime
                ORDER BY reservation.expiresAt ASC, reservation.id ASC
            """)
    List<LedgerReservationEntity> findExpiredReservationsForUpdate(
            @Param("status") LedgerReservationStatus status,
            @Param("currentTime") Instant currentTime,
            Pageable pageable);

    long countByStatus(LedgerReservationStatus status);
}
