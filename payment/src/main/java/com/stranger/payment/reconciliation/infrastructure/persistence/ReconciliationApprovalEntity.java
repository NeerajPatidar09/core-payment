package com.stranger.payment.reconciliation.infrastructure.persistence;


import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

import com.stranger.payment.reconciliation.infrastructure.enums.ReconciliationApprovalStatus;
import com.stranger.payment.reconciliation.infrastructure.enums.ReconciliationApprovalType;

@Entity
@Table(name = "reconciliation_approvals", indexes = {
        @Index(name = "idx_recon_approval_status", columnList = "status, created_at")
})
public class ReconciliationApprovalEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "approval_ref", nullable = false, unique = true)
    private String approvalRef;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "discrepancy_id", nullable = false)
    private ReconciliationDiscrepancyEntity discrepancy;

    @Enumerated(EnumType.STRING)
    @Column(name = "approval_type", nullable = false, length = 30)
    private ReconciliationApprovalType approvalType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ReconciliationApprovalStatus status;

    @Column(name = "maker_ref", nullable = false, length = 100)
    private String makerRef;

    @Column(name = "checker_ref", length = 100)
    private String checkerRef;

    @Column(name = "maker_reason", nullable = false, length = 1000)
    private String makerReason;

    @Column(name = "checker_reason", length = 1000)
    private String checkerReason;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "decided_at")
    private Instant decidedAt;

    @Version
    private Long version;

    protected ReconciliationApprovalEntity() {
    }

    public static ReconciliationApprovalEntity create(
            ReconciliationDiscrepancyEntity discrepancy,
            ReconciliationApprovalType approvalType,
            String makerRef,
            String makerReason) {
        if (makerRef == null || makerRef.isBlank()) {
            throw new IllegalArgumentException("Maker reference is required");
        }

        if (makerReason == null || makerReason.isBlank()) {
            throw new IllegalArgumentException("Maker reason is required");
        }

        ReconciliationApprovalEntity approval = new ReconciliationApprovalEntity();

        approval.approvalRef = "RAPP-" + UUID.randomUUID();
        approval.discrepancy = discrepancy;
        approval.approvalType = approvalType;
        approval.status = ReconciliationApprovalStatus.PENDING;
        approval.makerRef = makerRef;
        approval.makerReason = makerReason;
        approval.createdAt = Instant.now();

        return approval;
    }

    public void approve(String checkerRef, String reason) {
        validateChecker(checkerRef, reason);

        this.status = ReconciliationApprovalStatus.APPROVED;
        this.checkerRef = checkerRef;
        this.checkerReason = reason;
        this.decidedAt = Instant.now();
    }

    public void reject(String checkerRef, String reason) {
        validateChecker(checkerRef, reason);

        this.status = ReconciliationApprovalStatus.REJECTED;
        this.checkerRef = checkerRef;
        this.checkerReason = reason;
        this.decidedAt = Instant.now();
    }

    private void validateChecker(String checkerRef, String reason) {
        if (status != ReconciliationApprovalStatus.PENDING) {
            throw new IllegalStateException(
                    "Approval request is no longer pending");
        }

        if (checkerRef == null || checkerRef.isBlank()) {
            throw new IllegalArgumentException(
                    "Checker reference is required");
        }

        if (checkerRef.equals(makerRef)) {
            throw new IllegalArgumentException(
                    "Maker cannot approve their own request");
        }

        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException(
                    "Checker decision reason is required");
        }
    }

    public String getApprovalRef() {
        return approvalRef;
    }

    public String getMakerRef() {
        return makerRef;
    }

    public String getCheckerRef() {
        return checkerRef;
    }

    public String getMakerReason() {
        return makerReason;
    }

    public String getCheckerReason() {
        return checkerReason;
    }

    public ReconciliationApprovalType getApprovalType() {
        return approvalType;
    }

    public ReconciliationApprovalStatus getStatus() {
        return status;
    }

    public ReconciliationDiscrepancyEntity getDiscrepancy() {
        return discrepancy;
    }
}
