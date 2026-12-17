package com.stranger.payment.ledger.api.request;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

import com.stranger.payment.ledger.infrastructure.persistence.enums.LedgerTransactionStatus;

public record LedgerPostingResult(String ledgerTransactionRef, String paymentRef, LedgerTransactionStatus status,
        BigDecimal amount, String currency, Instant postedAt, boolean replayed) {

    public LedgerPostingResult {

        if (ledgerTransactionRef == null || ledgerTransactionRef.isBlank()) {
            throw new IllegalArgumentException("Ledger transaction reference is required");
        }
        Objects.requireNonNull(status, "Transaction status is required");
        Objects.requireNonNull(amount, "Amount is required");
        if (amount.signum() <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero");
        }
        if (currency == null || !currency.matches("[A-Z]{3}")) {
            throw new IllegalArgumentException("Currency must be a valid three-letter uppercase code");
        }
        if (status == LedgerTransactionStatus.POSTED && postedAt == null) {
            throw new IllegalArgumentException("Posted timestamp is required for a POSTED transaction");
        }
        if (status != LedgerTransactionStatus.POSTED && postedAt != null) {
            throw new IllegalArgumentException("Posted timestamp is only allowed for POSTED transactions");
        }
    }
}