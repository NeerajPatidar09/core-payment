package com.stranger.payment.reconciliation.infrastructure.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.stranger.payment.reconciliation.infrastructure.persistence.ReconciliationAuditEntity;

import java.util.List;

public interface ReconciliationAuditRepository
        extends JpaRepository<ReconciliationAuditEntity, Long> {

    List<ReconciliationAuditEntity>
    findByDiscrepancy_IdOrderByOccurredAtAsc(Long discrepancyId);
}
