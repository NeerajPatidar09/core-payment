package com.stranger.payment.ledger.api.request;

import java.math.BigDecimal;

public record LedgerIntegrityResult(
        String ledgerAccountRef,
        String currency,
        BigDecimal ledgerBalance,
        BigDecimal projectionBalance,
        BigDecimal reservedBalance,
        BigDecimal difference,
        boolean balanced
) {}