package com.stranger.payment.ledger.infrastructure.persistence.repository;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.stranger.payment.ledger.infrastructure.persistence.LedgerEntryEntity;
import com.stranger.payment.ledger.infrastructure.persistence.enums.LedgerEntryType;

public interface LedgerEntryRepository
        extends JpaRepository<LedgerEntryEntity, Long> {

    List<LedgerEntryEntity> findByLedgerTransaction_Id(
            Long transactionId);

    Page<LedgerEntryEntity> findByLedgerAccount_IdOrderByCreatedAtDesc(
            Long ledgerAccountId,
            Pageable pageable);

    List<LedgerEntryEntity> findByLedgerAccount_IdAndLedgerTransaction_Id(
            Long ledgerAccountId,
            Long transactionId);

    boolean existsByEntryRef(String entryRef);

    @Query("""
                SELECT COALESCE(SUM(entry.amount), 0)
                FROM LedgerEntryEntity entry
                WHERE entry.ledgerTransaction.id = :transactionId
                  AND entry.entryType = :entryType
            """)
    BigDecimal calculateTotalByTransactionAndType(
            @Param("transactionId") Long transactionId,
            @Param("entryType") LedgerEntryType entryType);

    @Query("""
                SELECT COALESCE(SUM(entry.amount), 0)
                FROM LedgerEntryEntity entry
                WHERE entry.ledgerAccount.id = :accountId
                  AND entry.entryType = :entryType
            """)
    BigDecimal calculateTotalByAccountAndType(@Param("accountId") Long accountId,
            @Param("entryType") LedgerEntryType entryType);

    @Query("""
                SELECT COUNT(entry)
                FROM LedgerEntryEntity entry
                WHERE entry.ledgerTransaction.id = :transactionId
            """)
    long countEntriesByTransaction(@Param("transactionId") Long transactionId);
}
