package com.stranger.payment.reconciliation.api.request;

import com.stranger.payment.reconciliation.infrastructure.enums.ReconciliationApprovalType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReconciliationApprovalRequest(

        @NotNull
        ReconciliationApprovalType approvalType,

        @NotBlank
        @Size(max = 1000)
        String reason

) {
}