package com.stranger.payment.reconciliation.infrastructure.persistence;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;

import com.stranger.payment.reconciliation.infrastructure.enums.ReconciliationApprovalType;
import com.stranger.payment.reconciliation.infrastructure.enums.ReconciliationDiscrepancyStatus;
import com.stranger.payment.reconciliation.infrastructure.enums.ReconciliationDiscrepancyType;

@Entity
@Table(name = "reconciliation_discrepancies", indexes = {
        @Index(name = "idx_recon_disc_status", columnList = "status"),
        @Index(name = "idx_recon_disc_account", columnList = "ledger_account_ref")
}, uniqueConstraints = {
        @UniqueConstraint(name = "uk_recon_run_account_type", columnNames = {
                "reconciliation_run_id",
                "ledger_account_ref",
                "discrepancy_type"
        })
})
public class ReconciliationDiscrepancyEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "discrepancy_ref", nullable = false, unique = true)
    private String discrepancyRef;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reconciliation_run_id", nullable = false)
    private ReconciliationRunEntity reconciliationRun;

    @Column(name = "ledger_account_ref", nullable = false, length = 100)
    private String ledgerAccountRef;

    @Column(length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(name = "discrepancy_type", nullable = false, length = 60)
    private ReconciliationDiscrepancyType discrepancyType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private ReconciliationDiscrepancyStatus status;

    @Column(name = "expected_balance", precision = 19, scale = 4)
    private BigDecimal expectedBalance;

    @Column(name = "actual_balance", precision = 19, scale = 4)
    private BigDecimal actualBalance;

    @Column(precision = 19, scale = 4)
    private BigDecimal difference;

    @Column(name = "resolution_note", length = 1000)
    private String resolutionNote;

    @Column(name = "assigned_to", length = 100)
    private String assignedTo;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    protected ReconciliationDiscrepancyEntity() {
    }

    public static ReconciliationDiscrepancyEntity create(
            ReconciliationRunEntity run,
            String accountRef,
            String currency,
            ReconciliationDiscrepancyType type,
            BigDecimal expected,
            BigDecimal actual,
            BigDecimal difference) {
        ReconciliationDiscrepancyEntity entity = new ReconciliationDiscrepancyEntity();

        entity.discrepancyRef = "RDIS-" + java.util.UUID.randomUUID();

        entity.reconciliationRun = run;
        entity.ledgerAccountRef = accountRef;
        entity.currency = currency;
        entity.discrepancyType = type;
        entity.expectedBalance = expected;
        entity.actualBalance = actual;
        entity.difference = difference;
        entity.status = ReconciliationDiscrepancyStatus.OPEN;
        entity.createdAt = Instant.now();

        return entity;
    }

    public void requestApproval() {

        if (status != ReconciliationDiscrepancyStatus.UNDER_INVESTIGATION
                && status != ReconciliationDiscrepancyStatus.OPEN) {
            throw new IllegalStateException(
                    "Discrepancy cannot be submitted for approval");
        }

        this.status = ReconciliationDiscrepancyStatus.PENDING_APPROVAL;
    }

    public void completeApprovedAction(
            ReconciliationApprovalType approvalType,
            String resolutionNote) {
        if (status != ReconciliationDiscrepancyStatus.PENDING_APPROVAL) {
            throw new IllegalStateException(
                    "Discrepancy is not awaiting approval");
        }

        if (approvalType == ReconciliationApprovalType.RESOLVE) {
            this.status = ReconciliationDiscrepancyStatus.RESOLVED;
        } else {
            this.status = ReconciliationDiscrepancyStatus.ACCEPTED;
        }

        this.resolutionNote = resolutionNote;
        this.resolvedAt = Instant.now();
    }

    public void rejectApproval() {

        if (status != ReconciliationDiscrepancyStatus.PENDING_APPROVAL) {
            throw new IllegalStateException(
                    "Discrepancy is not awaiting approval");
        }

        this.status = ReconciliationDiscrepancyStatus.UNDER_INVESTIGATION;
    }

    public void assign(String employeeRef) {
        if (status == ReconciliationDiscrepancyStatus.RESOLVED
                || status == ReconciliationDiscrepancyStatus.ACCEPTED) {
            throw new IllegalStateException(
                    "Closed discrepancy cannot be assigned");
        }

        this.assignedTo = employeeRef;
        this.status = ReconciliationDiscrepancyStatus.UNDER_INVESTIGATION;
    }

    public void resolve(String note) {
        requireOpenForAction();

        if (note == null || note.isBlank()) {
            throw new IllegalArgumentException(
                    "Resolution note is required");
        }

        this.resolutionNote = note;
        this.status = ReconciliationDiscrepancyStatus.RESOLVED;
        this.resolvedAt = Instant.now();
    }

    public void accept(String note) {
        requireOpenForAction();

        if (note == null || note.isBlank()) {
            throw new IllegalArgumentException(
                    "Acceptance reason is required");
        }

        this.resolutionNote = note;
        this.status = ReconciliationDiscrepancyStatus.ACCEPTED;
        this.resolvedAt = Instant.now();
    }

    private void requireOpenForAction() {
        if (status == ReconciliationDiscrepancyStatus.RESOLVED
                || status == ReconciliationDiscrepancyStatus.ACCEPTED) {
            throw new IllegalStateException(
                    "Discrepancy is already closed");
        }
    }

    public Long getId() {
        return id;
    }

    public String getDiscrepancyRef() {
        return discrepancyRef;
    }

    public ReconciliationDiscrepancyStatus getStatus() {
        return status;
    }

    public String getLedgerAccountRef() {
        return ledgerAccountRef;
    }
}
