package com.stranger.payment.reconciliation.infrastructure.repository;


import org.springframework.data.jpa.repository.JpaRepository;
import com.stranger.payment.reconciliation.infrastructure.persistence.ReconciliationRunEntity;

import java.util.Optional;

public interface ReconciliationRunRepository
        extends JpaRepository<ReconciliationRunEntity, Long> {

    Optional<ReconciliationRunEntity> findByRunRef(String runRef);
}