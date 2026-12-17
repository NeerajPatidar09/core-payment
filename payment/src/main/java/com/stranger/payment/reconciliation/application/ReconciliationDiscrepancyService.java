package com.stranger.payment.reconciliation.application;


import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.stranger.payment.reconciliation.infrastructure.persistence.ReconciliationDiscrepancyEntity;
import com.stranger.payment.reconciliation.infrastructure.repository.ReconciliationDiscrepancyRepository;

@Service
public class ReconciliationDiscrepancyService {

        private final ReconciliationDiscrepancyRepository repository;

        public ReconciliationDiscrepancyService(
                        ReconciliationDiscrepancyRepository repository) {
                this.repository = repository;
        }

        @Transactional
        public void assign(
                        String discrepancyRef,
                        String employeeRef) {
                ReconciliationDiscrepancyEntity discrepancy = getDiscrepancy(discrepancyRef);

                discrepancy.assign(employeeRef);
        }

        @Transactional
        public void resolve(
                        String discrepancyRef,
                        String resolutionNote) {
                ReconciliationDiscrepancyEntity discrepancy = getDiscrepancy(discrepancyRef);

                discrepancy.resolve(resolutionNote);
        }

        @Transactional
        public void accept(
                        String discrepancyRef,
                        String acceptanceReason) {
                ReconciliationDiscrepancyEntity discrepancy = getDiscrepancy(discrepancyRef);

                discrepancy.accept(acceptanceReason);
        }

        private ReconciliationDiscrepancyEntity getDiscrepancy(
                        String discrepancyRef) {
                return repository.findByDiscrepancyRef(discrepancyRef)
                                .orElseThrow(() -> new IllegalArgumentException(
                                                "Discrepancy not found: " + discrepancyRef));
        }
}