package com.stranger.payment.reconciliation.application;

import com.stranger.payment.reconciliation.infrastructure.enums.ReconciliationApprovalStatus;
import com.stranger.payment.reconciliation.infrastructure.enums.ReconciliationApprovalType;
import com.stranger.payment.reconciliation.infrastructure.enums.ReconciliationAuditAction;
import com.stranger.payment.reconciliation.infrastructure.persistence.ReconciliationApprovalEntity;
import com.stranger.payment.reconciliation.infrastructure.persistence.ReconciliationAuditEntity;
import com.stranger.payment.reconciliation.infrastructure.persistence.ReconciliationDiscrepancyEntity;
import com.stranger.payment.reconciliation.infrastructure.repository.ReconciliationApprovalRepository;
import com.stranger.payment.reconciliation.infrastructure.repository.ReconciliationAuditRepository;
import com.stranger.payment.reconciliation.infrastructure.repository.ReconciliationDiscrepancyRepository;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReconciliationApprovalService {

        private final ReconciliationDiscrepancyRepository discrepancyRepository;
        private final ReconciliationApprovalRepository approvalRepository;
        private final ReconciliationAuditRepository auditRepository;

        public ReconciliationApprovalService(
                        ReconciliationDiscrepancyRepository discrepancyRepository,
                        ReconciliationApprovalRepository approvalRepository,
                        ReconciliationAuditRepository auditRepository) {
                this.discrepancyRepository = discrepancyRepository;
                this.approvalRepository = approvalRepository;
                this.auditRepository = auditRepository;
        }

        @Transactional
        public String requestApproval(
                        String discrepancyRef,
                        String makerRef,
                        ReconciliationApprovalType type,
                        String reason) {
                ReconciliationDiscrepancyEntity discrepancy = discrepancyRepository
                                .findByDiscrepancyRefForUpdate(discrepancyRef)
                                .orElseThrow(() -> new IllegalArgumentException(
                                                "Discrepancy not found: " + discrepancyRef));

                if (approvalRepository.existsByDiscrepancy_IdAndStatus(
                                discrepancy.getId(),
                                ReconciliationApprovalStatus.PENDING)) {
                        throw new IllegalStateException(
                                        "A pending approval already exists for this discrepancy");
                }

                String previousStatus = discrepancy.getStatus().name();

                discrepancy.requestApproval();

                ReconciliationApprovalEntity approval = ReconciliationApprovalEntity.create(
                                discrepancy,
                                type,
                                makerRef,
                                reason);

                approvalRepository.save(approval);

                auditRepository.save(
                                ReconciliationAuditEntity.create(
                                                discrepancy,
                                                ReconciliationAuditAction.APPROVAL_REQUESTED,
                                                makerRef,
                                                previousStatus,
                                                discrepancy.getStatus().name(),
                                                reason,
                                                approval.getApprovalRef()));

                return approval.getApprovalRef();
        }

        @Transactional
        public void approve(
                        String approvalRef,
                        String checkerRef,
                        String reason) {
                ReconciliationApprovalEntity approval = approvalRepository.findByApprovalRefForUpdate(approvalRef)
                                .orElseThrow(() -> new IllegalArgumentException(
                                                "Approval not found: " + approvalRef));

                ReconciliationDiscrepancyEntity discrepancy = discrepancyRepository.findByDiscrepancyRefForUpdate(
                                approval.getDiscrepancy().getDiscrepancyRef())
                                .orElseThrow(() -> new IllegalArgumentException(
                                                "Discrepancy not found"));

                String previousStatus = discrepancy.getStatus().name();

                approval.approve(checkerRef, reason);

                discrepancy.completeApprovedAction(
                                approval.getApprovalType(),
                                approval.getMakerReason());

                auditRepository.save(
                                ReconciliationAuditEntity.create(
                                                discrepancy,
                                                ReconciliationAuditAction.APPROVAL_GRANTED,
                                                checkerRef,
                                                previousStatus,
                                                discrepancy.getStatus().name(),
                                                reason,
                                                approval.getApprovalRef()));
        }

        @Transactional
        public void reject(
                        String approvalRef,
                        String checkerRef,
                        String reason) {
                ReconciliationApprovalEntity approval = approvalRepository.findByApprovalRefForUpdate(approvalRef)
                                .orElseThrow(() -> new IllegalArgumentException(
                                                "Approval not found: " + approvalRef));

                ReconciliationDiscrepancyEntity discrepancy = discrepancyRepository.findByDiscrepancyRefForUpdate(
                                approval.getDiscrepancy().getDiscrepancyRef())
                                .orElseThrow(() -> new IllegalArgumentException(
                                                "Discrepancy not found"));

                String previousStatus = discrepancy.getStatus().name();

                approval.reject(checkerRef, reason);
                discrepancy.rejectApproval();

                auditRepository.save(
                                ReconciliationAuditEntity.create(
                                                discrepancy,
                                                ReconciliationAuditAction.APPROVAL_REJECTED,
                                                checkerRef,
                                                previousStatus,
                                                discrepancy.getStatus().name(),
                                                reason,
                                                approval.getApprovalRef()));
        }

        @Transactional(readOnly = true)
        public List<ReconciliationAuditEntity> getAuditHistory(
                        String discrepancyRef) {
                ReconciliationDiscrepancyEntity discrepancy = discrepancyRepository.findByDiscrepancyRef(discrepancyRef)
                                .orElseThrow(() -> new IllegalArgumentException(
                                                "Discrepancy not found"));

                return auditRepository
                                .findByDiscrepancy_IdOrderByOccurredAtAsc(
                                                discrepancy.getId());
        }
}
