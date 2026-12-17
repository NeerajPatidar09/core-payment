package com.stranger.payment.account.infrastructure.presistence.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.stranger.payment.account.infrastructure.presistence.AccountBalanceProjectionEntity;

import jakarta.persistence.LockModeType;

public interface AccountBalanceProjectionRepository
        extends JpaRepository<AccountBalanceProjectionEntity, Long> {

    Optional<AccountBalanceProjectionEntity> findByLedgerAccount_Id(Long ledgerAccountId);

    boolean existsByLedgerAccount_Id(Long ledgerAccountId);

    /**
     * Lock one account balance projection.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
                SELECT projection
                FROM AccountBalanceProjectionEntity projection
                WHERE projection.ledgerAccount.id = :accountId
            """)
    Optional<AccountBalanceProjectionEntity> findByAccountIdForUpdate(
            @Param("accountId") Long accountId);

    /**
     * Lock multiple account projections in ascending account ID order.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
                SELECT projection
                FROM AccountBalanceProjectionEntity projection
                WHERE projection.ledgerAccount.id IN :accountIds
                ORDER BY projection.ledgerAccount.id ASC
            """)
    List<AccountBalanceProjectionEntity> findAllByAccountIdsForUpdate(
            @Param("accountIds") List<Long> accountIds);
}
