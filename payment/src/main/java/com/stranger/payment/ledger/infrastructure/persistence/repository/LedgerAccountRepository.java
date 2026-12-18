package com.stranger.payment.ledger.infrastructure.persistence.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.stranger.payment.ledger.infrastructure.persistence.LedgerAccountEntity;
import com.stranger.payment.ledger.infrastructure.persistence.enums.LedgerAccountStatus;

import jakarta.persistence.LockModeType;

public interface LedgerAccountRepository extends JpaRepository<LedgerAccountEntity, Long> {
        Optional<LedgerAccountEntity> findByLedgerAccountRef(String ledgerAccountRef);

        List<LedgerAccountEntity> findByOwnerRef(String ownerRef);

        List<LedgerAccountEntity> findByOwnerRefAndStatus(String ownerRef, LedgerAccountStatus status);

        boolean existsByLedgerAccountRef(String ledgerAccountRef);

        @Lock(LockModeType.PESSIMISTIC_WRITE)
        @Query("""
                            SELECT account
                            FROM LedgerAccountEntity account
                            WHERE account.id = :accountId
                        """)
        Optional<LedgerAccountEntity> findByIdForUpdate(
                        @Param("accountId") Long accountId);

        @Lock(LockModeType.PESSIMISTIC_WRITE)
        @Query("""
                            SELECT account
                            FROM LedgerAccountEntity account
                            WHERE account.ledgerAccountRef = :accountRef
                        """)
        Optional<LedgerAccountEntity> findByRefForUpdate(
                        @Param("accountRef") String accountRef);

        List<LedgerAccountEntity> findAll();
        Page<LedgerAccountEntity> findAllByOrderByIdAsc(Pageable pageable);
}
