package com.stranger.payment.ledger.infrastructure.persistence.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.stranger.payment.ledger.infrastructure.persistence.LedgerTransactionEntity;
import com.stranger.payment.ledger.infrastructure.persistence.enums.LedgerTransactionStatus;

import jakarta.persistence.LockModeType;

public interface LedgerTransactionRepository
        extends JpaRepository<LedgerTransactionEntity, Long> {

    Optional<LedgerTransactionEntity> findByLedgerTransactionRef(
        String ledgerTransactionRef
    );

    Optional<LedgerTransactionEntity> findByPostingIdempotencyKey(
        String postingIdempotencyKey
    );

    List<LedgerTransactionEntity> findByPaymentRef(
        String paymentRef
    );

    List<LedgerTransactionEntity> findByPaymentRefAndStatus(
        String paymentRef,
        LedgerTransactionStatus status
    );

    boolean existsByPostingIdempotencyKey(
        String postingIdempotencyKey
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT transaction
        FROM LedgerTransactionEntity transaction
        WHERE transaction.id = :transactionId
    """)
    Optional<LedgerTransactionEntity> findByIdForUpdate(
        @Param("transactionId") Long transactionId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT transaction
        FROM LedgerTransactionEntity transaction
        WHERE transaction.ledgerTransactionRef = :transactionRef
    """)
    Optional<LedgerTransactionEntity> findByRefForUpdate(
        @Param("transactionRef") String transactionRef
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT transaction
        FROM LedgerTransactionEntity transaction
        WHERE transaction.id = :originalTransactionId
    """)
    Optional<LedgerTransactionEntity> findOriginalForRefundUpdate(
        @Param("originalTransactionId") Long originalTransactionId
    );

    List<LedgerTransactionEntity>
        findByOriginalTransaction_Id(Long originalTransactionId);
}
