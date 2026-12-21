package com.stranger.payment.payment.api.request;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record ProcessInternalPaymentCommand(

        @NotBlank
        String senderWalletRef,

        @NotBlank
        String receiverWalletRef,

        @NotNull
        @DecimalMin("0.01")
        BigDecimal amount,

        @NotBlank
        @Pattern(regexp = "^[A-Z]{3}$")
        String currency,

        @NotBlank
        @Size(max = 128)
        String idempotencyKey,

        String description

) {}