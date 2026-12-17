package com.stranger.payment.reconciliation.application;

import org.springframework.stereotype.Service;

import com.stranger.payment.reconciliation.api.response.AccountReconciliationResult;
import com.stranger.payment.reconciliation.infrastructure.persistence.ReconciliationRunEntity;

import java.util.List;

@Service
public class ReconciliationRunService {

        private final LedgerReconciliationService reconciliationService;
        private final ReconciliationRunPersistenceService persistenceService;

        public ReconciliationRunService(
                        LedgerReconciliationService reconciliationService,
                        ReconciliationRunPersistenceService persistenceService) {
                this.reconciliationService = reconciliationService;
                this.persistenceService = persistenceService;
        }

        public String executeAccountReconciliation() {

                ReconciliationRunEntity run = persistenceService.startRun();

                try {
                        List<AccountReconciliationResult> results = reconciliationService.reconcileAllAccounts();

                        persistenceService.saveAccountDiscrepancies(
                                        run.getRunRef(),
                                        results);

                        long matched = results.stream()
                                        .filter(result -> result.status().name().equals("MATCHED"))
                                        .count();

                        long mismatched = results.size() - matched;

                        persistenceService.completeRun(
                                        run.getRunRef(),
                                        results.size(),
                                        matched,
                                        mismatched);

                        return run.getRunRef();

                } catch (Exception exception) {

                        persistenceService.failRun(
                                        run.getRunRef(),
                                        exception.getMessage());

                        throw exception;
                }
        }
}
