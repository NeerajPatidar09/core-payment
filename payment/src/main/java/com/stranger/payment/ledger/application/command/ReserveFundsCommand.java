package com.stranger.payment.ledger.application.command;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;

public record ReserveFundsCommand(
        @NotBlank String accountRef,
        @NotBlank String paymentRef,

        @NotNull
        @DecimalMin(value = "0.01")
        BigDecimal amount,

        @NotBlank
        @Pattern(regexp = "^[A-Z]{3}$")
        String currency,

        @NotBlank
        @Size(max = 128)
        String idempotencyKey,

        @NotNull
        Instant expiresAt
) {
    public ReserveFundsCommand {
        if (amount != null) {
            amount = amount.stripTrailingZeros();
        }
    }
}