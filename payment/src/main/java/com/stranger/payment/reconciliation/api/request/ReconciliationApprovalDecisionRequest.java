package com.stranger.payment.reconciliation.api.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ReconciliationApprovalDecisionRequest(@NotBlank @Size(max = 1000) String reason) {
}
