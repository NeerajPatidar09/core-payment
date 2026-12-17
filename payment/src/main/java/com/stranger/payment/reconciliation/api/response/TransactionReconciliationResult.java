package com.stranger.payment.reconciliation.api.response;

import java.math.BigDecimal;

public record TransactionReconciliationResult(

        String ledgerTransactionRef,

        BigDecimal totalDebit,

        BigDecimal totalCredit,

        boolean balanced

) {
}
