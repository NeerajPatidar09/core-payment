package com.stranger.payment.reconciliation.infrastructure.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.stranger.payment.reconciliation.infrastructure.enums.ReconciliationDiscrepancyStatus;
import com.stranger.payment.reconciliation.infrastructure.persistence.ReconciliationDiscrepancyEntity;

import jakarta.persistence.LockModeType;

import java.util.List;
import java.util.Optional;

public interface ReconciliationDiscrepancyRepository
                extends JpaRepository<ReconciliationDiscrepancyEntity, Long> {

        List<ReconciliationDiscrepancyEntity> findByReconciliationRun_Id(Long runId);

        Page<ReconciliationDiscrepancyEntity> findByStatus(
                        ReconciliationDiscrepancyStatus status,
                        Pageable pageable);

        long countByStatus(ReconciliationDiscrepancyStatus status);

        Optional<ReconciliationDiscrepancyEntity> findByDiscrepancyRef(
                        String discrepancyRef);

        @Lock(LockModeType.PESSIMISTIC_WRITE)
        @Query("""
                            SELECT d
                            FROM ReconciliationDiscrepancyEntity d
                            WHERE d.discrepancyRef = :discrepancyRef
                        """)
        Optional<ReconciliationDiscrepancyEntity> findByDiscrepancyRefForUpdate(
                        @Param("discrepancyRef") String discrepancyRef);
}
