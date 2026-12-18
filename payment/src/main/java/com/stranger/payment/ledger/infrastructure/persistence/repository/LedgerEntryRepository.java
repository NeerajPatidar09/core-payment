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
import com.stranger.payment.ledger.infrastructure.persistence.enums.LedgerTransactionStatus;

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

        @Query("""
                            SELECT
                                COALESCE(
                                    SUM(CASE WHEN e.entryType = :debit THEN e.amount ELSE 0 END),
                                    0
                                ) AS totalDebit,
                                COALESCE(
                                    SUM(CASE WHEN e.entryType = :credit THEN e.amount ELSE 0 END),
                                    0
                                ) AS totalCredit
                            FROM LedgerEntryEntity e
                            WHERE e.ledgerAccount.id = :accountId
                              AND e.ledgerTransaction.status = :postedStatus
                        """)
        AccountLedgerTotals calculatePostedTotals(
                        @Param("accountId") Long accountId,
                        @Param("debit") LedgerEntryType debit,
                        @Param("credit") LedgerEntryType credit,
                        @Param("postedStatus") LedgerTransactionStatus postedStatus);

        @Query("""
                            SELECT
                                COALESCE(
                                    SUM(CASE WHEN e.entryType = :debit THEN e.amount ELSE 0 END),
                                    0
                                ) AS totalDebit,
                                COALESCE(
                                    SUM(CASE WHEN e.entryType = :credit THEN e.amount ELSE 0 END),
                                    0
                                ) AS totalCredit
                            FROM LedgerEntryEntity e
                            WHERE e.ledgerTransaction.id = :transactionId
                        """)
        AccountLedgerTotals calculateTransactionTotals(
                        @Param("transactionId") Long transactionId,
                        @Param("debit") LedgerEntryType debit,
                        @Param("credit") LedgerEntryType credit);

        @Query("""
                            SELECT COUNT(e)
                            FROM LedgerEntryEntity e
                            WHERE e.ledgerAccount.id = :accountId
                              AND e.ledgerTransaction.status = :postedStatus
                              AND e.currency <> :currency
                        """)
        long countCurrencyMismatches(
                        @Param("accountId") Long accountId,
                        @Param("currency") String currency,
                        @Param("postedStatus") LedgerTransactionStatus postedStatus);

    @Query("""
    SELECT COALESCE(SUM(e.amount), 0)
    FROM LedgerEntryEntity e
    WHERE e.ledgerTransaction.id = :transactionId
      AND e.entryType = :entryType
    """)
BigDecimal sumAmountByTransactionAndEntryType(
        @Param("transactionId") Long transactionId,
        @Param("entryType") LedgerEntryType entryType
);
}
