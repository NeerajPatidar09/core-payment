package com.stranger.payment.ledger.application.command;

import java.math.BigDecimal;
import java.util.Objects;
import com.stranger.payment.ledger.infrastructure.persistence.enums.LedgerEntryType;

public record LedgerPostingLine(String ledgerAccountRef, LedgerEntryType entryType, BigDecimal amount) {
    public LedgerPostingLine {
        if (ledgerAccountRef == null || ledgerAccountRef.isBlank()) {
            throw new IllegalArgumentException("Ledger account reference is required");
        }
        Objects.requireNonNull(entryType, "Entry type is required");
        if (amount == null || amount.signum() <= 0 || amount.scale() > 2 || amount.precision() > 19) {
            throw new IllegalArgumentException("Invalid ledger entry amount");
        }
    }
}
