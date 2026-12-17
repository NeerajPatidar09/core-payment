package com.stranger.payment.reconciliation.infrastructure.persistence;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

import com.stranger.payment.reconciliation.infrastructure.enums.ReconciliationAuditAction;

@Entity
@Table(name = "reconciliation_audit", indexes = {
        @Index(name = "idx_recon_audit_discrepancy", columnList = "discrepancy_id, occurred_at"),
        @Index(name = "idx_recon_audit_actor", columnList = "actor_ref")
})
public class ReconciliationAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "audit_ref", nullable = false, unique = true)
    private String auditRef;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "discrepancy_id", nullable = false)
    private ReconciliationDiscrepancyEntity discrepancy;

    @Enumerated(EnumType.STRING)
    @Column(name = "action_type", nullable = false, length = 50)
    private ReconciliationAuditAction actionType;

    @Column(name = "actor_ref", nullable = false, length = 100)
    private String actorRef;

    @Column(name = "previous_status", length = 40)
    private String previousStatus;

    @Column(name = "new_status", length = 40)
    private String newStatus;

    @Column(name = "action_reason", nullable = false, length = 1000)
    private String actionReason;

    @Column(name = "approval_ref", length = 100)
    private String approvalRef;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    protected ReconciliationAuditEntity() {
    }

    public static ReconciliationAuditEntity create(
            ReconciliationDiscrepancyEntity discrepancy,
            ReconciliationAuditAction actionType,
            String actorRef,
            String previousStatus,
            String newStatus,
            String reason,
            String approvalRef) {
        if (actorRef == null || actorRef.isBlank()) {
            throw new IllegalArgumentException("Actor reference is required");
        }

        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("Audit reason is required");
        }

        ReconciliationAuditEntity audit = new ReconciliationAuditEntity();

        audit.auditRef = "RAUD-" + UUID.randomUUID();
        audit.discrepancy = discrepancy;
        audit.actionType = actionType;
        audit.actorRef = actorRef;
        audit.previousStatus = previousStatus;
        audit.newStatus = newStatus;
        audit.actionReason = reason;
        audit.approvalRef = approvalRef;
        audit.occurredAt = Instant.now();

        return audit;
    }

    public String getAuditRef() {
        return auditRef;
    }

    public String getActorRef() {
        return actorRef;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }
}