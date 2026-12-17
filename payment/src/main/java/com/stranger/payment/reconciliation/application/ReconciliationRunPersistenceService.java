package com.stranger.payment.reconciliation.application;


import com.stranger.payment.reconciliation.api.response.AccountReconciliationResult;
import com.stranger.payment.reconciliation.infrastructure.enums.ReconciliationDiscrepancyType;
import com.stranger.payment.reconciliation.infrastructure.enums.ReconciliationStatus;
import com.stranger.payment.reconciliation.infrastructure.persistence.ReconciliationDiscrepancyEntity;
import com.stranger.payment.reconciliation.infrastructure.persistence.ReconciliationRunEntity;
import com.stranger.payment.reconciliation.infrastructure.repository.ReconciliationDiscrepancyRepository;
import com.stranger.payment.reconciliation.infrastructure.repository.ReconciliationRunRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ReconciliationRunPersistenceService {

    private final ReconciliationRunRepository runRepository;
    private final ReconciliationDiscrepancyRepository discrepancyRepository;

    public ReconciliationRunPersistenceService(
            ReconciliationRunRepository runRepository,
            ReconciliationDiscrepancyRepository discrepancyRepository
    ) {
        this.runRepository = runRepository;
        this.discrepancyRepository = discrepancyRepository;
    }

    @Transactional
    public ReconciliationRunEntity startRun() {
        return runRepository.save(ReconciliationRunEntity.start());
    }

    @Transactional
    public void saveAccountDiscrepancies(
            String runRef,
            List<AccountReconciliationResult> results
    ) {
        ReconciliationRunEntity run = runRepository.findByRunRef(runRef)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Reconciliation run not found: " + runRef
                ));

        List<ReconciliationDiscrepancyEntity> discrepancies =
                results.stream()
                        .filter(result ->
                                result.status() != ReconciliationStatus.MATCHED)
                        .map(result -> ReconciliationDiscrepancyEntity.create(
                                run,
                                result.ledgerAccountRef(),
                                result.currency(),
                                mapType(result.status()),
                                result.expectedBalance(),
                                result.actualBalance(),
                                result.difference()
                        ))
                        .toList();

        discrepancyRepository.saveAll(discrepancies);
    }

    @Transactional
    public void completeRun(
            String runRef,
            long total,
            long matched,
            long mismatched
    ) {
        ReconciliationRunEntity run = runRepository.findByRunRef(runRef)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Reconciliation run not found: " + runRef
                ));

        run.complete(total, matched, mismatched);
    }

    @Transactional
    public void failRun(String runRef, String reason) {
        ReconciliationRunEntity run = runRepository.findByRunRef(runRef)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Reconciliation run not found: " + runRef
                ));

        run.fail(reason);
    }

    private ReconciliationDiscrepancyType mapType(
            ReconciliationStatus status
    ) {
        return switch (status) {
            case MISSING_PROJECTION ->
                    ReconciliationDiscrepancyType.MISSING_BALANCE_PROJECTION;

            case INVALID_LEDGER ->
                    ReconciliationDiscrepancyType.CURRENCY_MISMATCH;

            case MISMATCHED ->
                    ReconciliationDiscrepancyType.ACCOUNT_BALANCE_MISMATCH;

            case FAILED ->
                    ReconciliationDiscrepancyType.INVALID_LEDGER_ENTRY;

            case MATCHED ->
                    throw new IllegalArgumentException(
                            "Matched result is not a discrepancy"
                    );
        };
    }
}