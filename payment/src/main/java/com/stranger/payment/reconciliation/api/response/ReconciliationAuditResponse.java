package com.stranger.payment.reconciliation.api.response;

import java.time.Instant;

public record ReconciliationAuditResponse(
                String auditRef,
                String actorRef,
                String actionType,
                String previousStatus,
                String newStatus,
                String actionReason,
                String approvalRef,
                Instant occurredAt) {
}