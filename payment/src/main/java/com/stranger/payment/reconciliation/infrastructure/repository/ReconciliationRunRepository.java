package com.stranger.payment.reconciliation.infrastructure.repository;


import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.stranger.payment.reconciliation.infrastructure.persistence.ReconciliationRunEntity;

import jakarta.persistence.LockModeType;

import java.util.Optional;

public interface ReconciliationRunRepository
        extends JpaRepository<ReconciliationRunEntity, Long> {

    Optional<ReconciliationRunEntity> findByRunRef(String runRef);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
@Query("""
    SELECT r
    FROM ReconciliationRunEntity r
    WHERE r.runRef = :runRef
""")
Optional<ReconciliationRunEntity> findByRunRefForUpdate(
        @Param("runRef") String runRef
);
}