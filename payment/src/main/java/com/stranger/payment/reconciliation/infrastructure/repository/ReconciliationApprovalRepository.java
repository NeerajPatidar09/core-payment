package com.stranger.payment.reconciliation.infrastructure.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.stranger.payment.reconciliation.infrastructure.enums.ReconciliationApprovalStatus;
import com.stranger.payment.reconciliation.infrastructure.persistence.ReconciliationApprovalEntity;

import jakarta.persistence.LockModeType;

import java.util.Optional;

public interface ReconciliationApprovalRepository
                extends JpaRepository<ReconciliationApprovalEntity, Long> {

        Optional<ReconciliationApprovalEntity> findByApprovalRef(String approvalRef);

        @Lock(LockModeType.PESSIMISTIC_WRITE)
        @Query("""
                            SELECT a
                            FROM ReconciliationApprovalEntity a
                            WHERE a.approvalRef = :approvalRef
                        """)
        Optional<ReconciliationApprovalEntity> findByApprovalRefForUpdate(
                        @Param("approvalRef") String approvalRef);

        boolean existsByDiscrepancy_IdAndStatus(
                        Long discrepancyId,
                        ReconciliationApprovalStatus status);
}