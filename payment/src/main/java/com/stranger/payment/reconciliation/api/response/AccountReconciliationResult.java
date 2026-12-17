package com.stranger.payment.reconciliation.api.response;

import java.math.BigDecimal;
import com.stranger.payment.reconciliation.infrastructure.enums.ReconciliationStatus;

public record AccountReconciliationResult(String ledgerAccountRef, String currency, BigDecimal expectedBalance,
                BigDecimal actualBalance, BigDecimal difference, ReconciliationStatus status

) {
}
