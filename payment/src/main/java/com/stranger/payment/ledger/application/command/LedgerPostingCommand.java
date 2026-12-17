package com.stranger.payment.ledger.application.command;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import com.stranger.payment.ledger.infrastructure.persistence.enums.LedgerTransactionType;

public record LedgerPostingCommand(
        String ledgerTransactionRef,
        String postingIdempotencyKey,
        String paymentRef,
        LedgerTransactionType transactionType,
        BigDecimal amount,
        String currency,
        String description,
        String reservationRef,
        List<LedgerPostingLine> entries) {
    public LedgerPostingCommand {

        requireText(ledgerTransactionRef, "Transaction reference");
        requireText(postingIdempotencyKey, "Idempotency key");
        requireText(paymentRef, "Payment reference");

        Objects.requireNonNull(
                transactionType,
                "Transaction type is required");

        if (amount == null || amount.signum() <= 0
                || amount.scale() > 2
                || amount.precision() > 19) {
            throw new IllegalArgumentException(
                    "Invalid transaction amount");
        }

        if (currency == null
                || !currency.matches("^[A-Z]{3}$")) {
            throw new IllegalArgumentException(
                    "Invalid currency");
        }

        if (entries == null || entries.size() < 2) {
            throw new IllegalArgumentException(
                    "At least two ledger entries are required");
        }

        entries = List.copyOf(entries);

        if (entries.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException(
                    "Ledger entries cannot contain null values");
        }

        BigDecimal totalDebit = entries.stream()
                .filter(e -> e.entryType() == com.stranger.payment.ledger.infrastructure.persistence.enums.LedgerEntryType.DEBIT)
                .map(LedgerPostingLine::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalCredit = entries.stream()
                .filter(e -> e.entryType() == com.stranger.payment.ledger.infrastructure.persistence.enums.LedgerEntryType.CREDIT)
                .map(LedgerPostingLine::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (totalDebit.compareTo(totalCredit) != 0) {
            throw new IllegalArgumentException(
                    "Ledger entries are not balanced");
        }
    }

    private static void requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    field + " is required");
        }
    }
}
